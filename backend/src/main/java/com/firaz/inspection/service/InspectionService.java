package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.firaz.inspection.dto.AuditDto;
import com.firaz.inspection.dto.CreateInspectionRequest;
import com.firaz.inspection.dto.FieldError;
import com.firaz.inspection.dto.InspectionDto;
import com.firaz.inspection.dto.InspectionPage;
import com.firaz.inspection.dto.InspectionSummaryDto;
import com.firaz.inspection.dto.Cursor;
import com.firaz.inspection.dto.ListQuery;
import com.firaz.inspection.dto.ItemRequest;
import com.firaz.inspection.dto.TransitionRequest;
import com.firaz.inspection.dto.UpdateInspectionRequest;
import com.firaz.inspection.entity.Inspection;
import com.firaz.inspection.entity.InspectionItem;
import com.firaz.inspection.entity.InspectionStatus;
import com.firaz.inspection.entity.ItemCondition;
import com.firaz.inspection.entity.Vehicle;
import com.firaz.inspection.error.ApiException;
import com.firaz.inspection.repository.InspectionRepository;
import com.firaz.inspection.repository.VehicleRepository;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class InspectionService {

	private final InspectionRepository inspectionRepository;
	private final VehicleRepository vehicleRepository;
	private final InspectionValidator validator;
	private final AuditService auditService;

	public InspectionService(InspectionRepository inspectionRepository, VehicleRepository vehicleRepository,
			InspectionValidator validator, AuditService auditService) {
		this.inspectionRepository = inspectionRepository;
		this.vehicleRepository = vehicleRepository;
		this.validator = validator;
		this.auditService = auditService;
	}

	@Transactional
	public InspectionDto create(CreateInspectionRequest request) {
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId());
		if (vehicle == null) {
			throw ApiException.notFound("Vehicle not found");
		}

		List<ItemRequest> itemRequests = request.items() == null ? List.of() : request.items();
		List<FieldError> errors = validator.validateItems(request.hasKey(), itemRequests);
		if (!errors.isEmpty()) {
			throw ApiException.badRequest("Validation failed", errors);
		}

		Inspection inspection = new Inspection();
		inspection.vehicle = vehicle;
		inspection.inspectorName = request.inspectorName();
		inspection.hasKey = request.hasKey();
		inspection.status = InspectionStatus.DRAFT;

		for (ItemRequest itemRequest : itemRequests) {
			inspection.items.add(toItem(inspection, itemRequest));
		}

		// flush supaya created_at dan updated_at sudah terisi sebelum dibaca
		inspectionRepository.persistAndFlush(inspection);
		return InspectionDto.from(inspection);
	}

	// E4
	@Transactional
	public InspectionDto get(UUID id) {
		Inspection inspection = inspectionRepository.findWithItems(id);
		if (inspection == null) {
			throw ApiException.notFound("Inspection not found");
		}
		return InspectionDto.from(inspection);
	}

	// E3
	@Transactional
	public InspectionDto update(UUID id, UpdateInspectionRequest request) {
		// Kunci baris ini sampai transaksi selesai, supaya dua PUT bersamaan tidak saling menimpa.
		Inspection inspection = inspectionRepository.findById(id, LockModeType.PESSIMISTIC_WRITE);
		if (inspection == null) {
			throw ApiException.notFound("Inspection not found");
		}

		// R6: hanya DRAFT dan RECHECK yang boleh diubah.
		if (inspection.status != InspectionStatus.DRAFT && inspection.status != InspectionStatus.RECHECK) {
			throw ApiException.conflict("Inspection cannot be modified", List.of(
					new FieldError("status", inspection.status + " inspections cannot be modified")));
		}
		// R6: version basi ditolak.
		if (inspection.version != request.version()) {
			throw ApiException.conflict("Stale version", List.of(
					new FieldError("version", "expected " + inspection.version + " but got " + request.version())));
		}

		boolean hasKey = request.hasKey() != null ? request.hasKey() : inspection.hasKey;
		List<ItemRequest> itemRequests = request.items() != null ? request.items() : currentItems(inspection);

		List<FieldError> errors = new ArrayList<>();
		if (request.inspectorName() != null && request.inspectorName().isBlank()) {
			errors.add(new FieldError("inspector_name", "must not be blank"));
		}
		errors.addAll(validator.validateItems(hasKey, itemRequests));
		if (!errors.isEmpty()) {
			throw ApiException.badRequest("Validation failed", errors);
		}

		if (request.inspectorName() != null) {
			inspection.inspectorName = request.inspectorName();
		}
		inspection.hasKey = hasKey;

		if (request.items() != null) {
			inspection.items.clear();
			// hapus item lama dulu, kalau tidak point_code yang sama bentrok dengan UNIQUE
			inspectionRepository.flush();
			for (ItemRequest itemRequest : request.items()) {
				inspection.items.add(toItem(inspection, itemRequest));
			}
		}

		inspection.version++;
		inspectionRepository.flush();
		return InspectionDto.from(inspection);
	}

	// E6
	@Transactional
	public InspectionDto transition(UUID id, TransitionRequest request) {
		// Kunci baris, supaya dua transisi bersamaan tidak sama-sama lolos dan audit tidak tertulis dua kali.
		Inspection inspection = inspectionRepository.findById(id, LockModeType.PESSIMISTIC_WRITE);
		if (inspection == null) {
			throw ApiException.notFound("Inspection not found");
		}

		InspectionStatus target = parseStatus(request.to());
		if (target == null) {
			throw ApiException.badRequest("Validation failed", List.of(
				new FieldError("to", "must be DRAFT, SUBMITTED, APPROVED or RECHECK")));
		}

		// R4
		InspectionStatus from = inspection.status;
		if (!from.canMoveTo(target)) {
			throw ApiException.conflict("Illegal transition", List.of(
					new FieldError("to", from + " cannot move to " + target)));
		}

		// R5
		if (target == InspectionStatus.SUBMITTED) {
			List<String> filled = new ArrayList<>();
			for (InspectionItem item : inspection.items) {
				filled.add(item.pointCode);
			}
			List<FieldError> missing = validator.missingPoints(filled);
			if (!missing.isEmpty()) {
				throw ApiException.badRequest("Inspection is incomplete", missing);
			}
		}

		inspection.status = target;
		inspection.version++;
		inspectionRepository.flush();

		// R7: audit ditulis terakhir, masih di dalam transaksi. Kalau MongoDB gagal, exception membatalkan
		// perubahan status di PostgreSQL, jadi tidak ada perubahan status tanpa catatan audit.
		Map<String, Object> meta = new HashMap<>();
		if (request.note() != null) {
			meta.put("note", request.note());
		}
		auditService.record(inspection.id, "STATUS_CHANGE", from.name(), target.name(), request.actor(), meta);

		return InspectionDto.from(inspection);
	}

	// E5
	@Transactional
	public InspectionPage list(ListQuery query) {
		PanacheQuery<Inspection> search = inspectionRepository.search(query.status(), query.vehicleId(), query.cursor());
		int limit = query.limit();

		Long total = null;
		long offset = 0;
		boolean empty = false;
		if (query.cursor() == null) {
			total = search.count();
			offset = (long) (query.page() - 1) * limit;
			// Halaman di luar jangkauan: tidak perlu mengambil baris sama sekali.
			empty = offset >= total;
		}

		List<Inspection> rows = empty ? List.of() : search.range((int) offset, (int) (offset + limit)).list();
		// Ambil satu baris lebih; kalau ada, masih ada halaman berikutnya.
		String nextCursor = null;
		if (rows.size() > limit) {
			rows = rows.subList(0, limit);
			Inspection last = rows.get(limit - 1);
			nextCursor = new Cursor(last.updatedAt, last.id).encode();
		}

		List<InspectionSummaryDto> items = new ArrayList<>(rows.size());
		for (Inspection inspection : rows) {
			items.add(InspectionSummaryDto.from(inspection));
		}
		return new InspectionPage(items, total, nextCursor);
	}

	// E8
	public List<AuditDto> audit(UUID id) {
		if (inspectionRepository.findById(id) == null) {
			throw ApiException.notFound("Inspection not found");
		}
		return auditService.findByInspection(id);
	}

	private InspectionStatus parseStatus(String value) {
		try {
			return InspectionStatus.valueOf(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	static InspectionItem toItem(Inspection inspection, ItemRequest itemRequest) {
		InspectionItem item = new InspectionItem();
		item.inspection = inspection;
		item.pointCode = itemRequest.pointCode();
		item.condition = ItemCondition.valueOf(itemRequest.condition());
		item.note = itemRequest.note();
		item.photoRefs = itemRequest.photoRefs() == null ? new ArrayList<>() : new ArrayList<>(itemRequest.photoRefs());
		return item;
	}

	private List<ItemRequest> currentItems(Inspection inspection) {
		List<ItemRequest> result = new ArrayList<>();
		for (InspectionItem item : inspection.items) {
			result.add(new ItemRequest(item.pointCode, item.condition.name(), item.note, item.photoRefs));
		}
		return result;
	}
}
