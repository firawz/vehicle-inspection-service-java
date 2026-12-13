package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.firaz.inspection.dto.CreateInspectionRequest;
import com.firaz.inspection.dto.FieldError;
import com.firaz.inspection.dto.InspectionDto;
import com.firaz.inspection.dto.ItemRequest;
import com.firaz.inspection.dto.UpdateInspectionRequest;
import com.firaz.inspection.entity.Inspection;
import com.firaz.inspection.entity.InspectionItem;
import com.firaz.inspection.entity.InspectionStatus;
import com.firaz.inspection.entity.ItemCondition;
import com.firaz.inspection.entity.Vehicle;
import com.firaz.inspection.error.ApiException;
import com.firaz.inspection.repository.InspectionRepository;
import com.firaz.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class InspectionService {

	private final InspectionRepository inspectionRepository;
	private final VehicleRepository vehicleRepository;
	private final InspectionValidator validator;

	public InspectionService(InspectionRepository inspectionRepository, VehicleRepository vehicleRepository,
			InspectionValidator validator) {
		this.inspectionRepository = inspectionRepository;
		this.vehicleRepository = vehicleRepository;
		this.validator = validator;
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

	private InspectionItem toItem(Inspection inspection, ItemRequest itemRequest) {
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
