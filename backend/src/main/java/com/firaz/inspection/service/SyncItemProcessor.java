package com.firaz.inspection.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.firaz.inspection.dto.FieldError;
import com.firaz.inspection.dto.ItemRequest;
import com.firaz.inspection.dto.SyncInspectionRequest;
import com.firaz.inspection.dto.SyncResult;
import com.firaz.inspection.entity.Inspection;
import com.firaz.inspection.entity.InspectionItem;
import com.firaz.inspection.entity.InspectionStatus;
import com.firaz.inspection.entity.Vehicle;
import com.firaz.inspection.repository.InspectionRepository;
import com.firaz.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

// Memproses SATU inspeksi dari batch sync (E7) dalam satu transaksi.
// Urutan evaluasi mengikuti kontrak: baru -> CREATED; sama persis -> DUPLICATE;
// APPROVED/SUBMITTED atau base_version basi -> CONFLICT; selain itu UPDATED atau REJECTED.
@ApplicationScoped
public class SyncItemProcessor {

	private static final int MAX_NAME_LENGTH = 100;

	private final InspectionRepository inspectionRepository;
	private final VehicleRepository vehicleRepository;
	private final InspectionValidator validator;
	private final AuditService auditService;
	private final EntityManager entityManager;

	public SyncItemProcessor(InspectionRepository inspectionRepository, VehicleRepository vehicleRepository,
			InspectionValidator validator, AuditService auditService, EntityManager entityManager) {
		this.inspectionRepository = inspectionRepository;
		this.vehicleRepository = vehicleRepository;
		this.validator = validator;
		this.auditService = auditService;
		this.entityManager = entityManager;
	}

	@Transactional
	public SyncResult process(SyncInspectionRequest item, String deviceId) {
		if (item == null) {
			List<FieldError> errors = List.of(new FieldError("inspections", "item must not be null"));
			audit(null, "SYNC_REJECTED", null, null, deviceId, null, null, errors);
			return SyncResult.rejected(null, null, null, errors);
		}

		UUID clientId = parseClientId(item.clientId());
		if (clientId == null) {
			List<FieldError> errors = List.of(new FieldError("client_id", "must be a valid UUID"));
			audit(null, "SYNC_REJECTED", null, null, deviceId, item, null, errors);
			return SyncResult.rejected(item.clientId(), null, null, errors);
		}

		// Dua request dengan client_id yang sama berjalan bergantian, bukan bersamaan. 
		// Yang kedua menunggu sampai yang pertama commit, lalu melihat datanya dan menjadi DUPLICATE atau CONFLICT.
		entityManager.createNativeQuery("select cast(pg_advisory_xact_lock(hashtext(?1)) as varchar)")
				.setParameter(1, clientId.toString())
				.getSingleResult();

		Vehicle vehicle = item.vehicleId() == null ? null : vehicleRepository.findById(item.vehicleId());
		Inspection existing = inspectionRepository.findByClientIdForUpdate(clientId);

		if (existing == null) {
			return createNew(item, clientId, vehicle, deviceId);
		}
		if (isIdentical(existing, item)) {
			// Sama persis dengan data server: tidak ada perubahan dan tidak ada audit.
			return SyncResult.duplicate(item.clientId(), existing.id, existing.version);
		}
		boolean finalStatus = existing.status == InspectionStatus.APPROVED
				|| existing.status == InspectionStatus.SUBMITTED;
		boolean staleVersion = item.baseVersion() == null || item.baseVersion() != existing.version;
		if (finalStatus || staleVersion) {
			audit(existing.id, "SYNC_CONFLICT", existing.status.name(), existing.status.name(), deviceId, item,
					existing.version, List.of());
			return SyncResult.conflict(item.clientId(), existing.id, existing.version, existing.status.name());
		}
		return updateExisting(existing, item, vehicle, deviceId);
	}

	private SyncResult createNew(SyncInspectionRequest item, UUID clientId, Vehicle vehicle, String deviceId) {
		List<FieldError> errors = validatePayload(item, vehicle);
		if (!errors.isEmpty()) {
			audit(null, "SYNC_REJECTED", null, null, deviceId, item, null, errors);
			return SyncResult.rejected(item.clientId(), null, null, errors);
		}

		Inspection inspection = new Inspection();
		inspection.vehicle = vehicle;
		inspection.clientId = clientId;
		inspection.inspectorName = item.inspectorName();
		inspection.hasKey = item.hasKey();
		inspection.status = InspectionStatus.valueOf(item.status());
		for (ItemRequest itemRequest : itemsOf(item)) {
			inspection.items.add(InspectionService.toItem(inspection, itemRequest));
		}
		inspectionRepository.persistAndFlush(inspection);

		audit(inspection.id, "SYNC_CREATED", null, inspection.status.name(), deviceId, item, inspection.version,
				List.of());
		return SyncResult.created(item.clientId(), inspection.id, inspection.version);
	}

	private SyncResult updateExisting(Inspection existing, SyncInspectionRequest item, Vehicle vehicle,
			String deviceId) {
		List<FieldError> errors = validatePayload(item, vehicle);
		InspectionStatus target = effectiveStatus(existing.status, parseStatus(item.status()));
		// Status server DRAFT atau RECHECK. Pindah status tetap harus sah menurut R4.
		// Status di luar DRAFT/SUBMITTED sudah dilaporkan validatePayload, jadi tidak dilaporkan dua kali.
		if (isDeviceStatus(item.status()) && target != existing.status && !existing.status.canMoveTo(target)) {
			errors.add(new FieldError("status", existing.status + " cannot move to " + target));
		}
		if (!errors.isEmpty()) {
			audit(existing.id, "SYNC_REJECTED", existing.status.name(), existing.status.name(), deviceId, item,
					existing.version, errors);
			return SyncResult.rejected(item.clientId(), existing.id, existing.version, errors);
		}

		InspectionStatus from = existing.status;
		existing.vehicle = vehicle;
		existing.inspectorName = item.inspectorName();
		existing.hasKey = item.hasKey();
		existing.status = target;

		existing.items.clear();
		// hapus item lama dulu, kalau tidak point_code yang sama bentrok dengan UNIQUE
		inspectionRepository.flush();
		for (ItemRequest itemRequest : itemsOf(item)) {
			existing.items.add(InspectionService.toItem(existing, itemRequest));
		}
		existing.version++;
		inspectionRepository.flush();

		audit(existing.id, "SYNC_UPDATED", from.name(), target.name(), deviceId, item, existing.version, List.of());
		return SyncResult.updated(item.clientId(), existing.id, existing.version);
	}

	// R1 sampai R3 untuk item, R5 kalau statusnya SUBMITTED, ditambah field dasar inspeksi.
	private List<FieldError> validatePayload(SyncInspectionRequest item, Vehicle vehicle) {
		List<FieldError> errors = new ArrayList<>();

		if (item.vehicleId() == null) {
			errors.add(new FieldError("vehicle_id", "is required"));
		} else if (vehicle == null) {
			errors.add(new FieldError("vehicle_id", "vehicle not found"));
		}
		if (item.inspectorName() == null || item.inspectorName().isBlank()) {
			errors.add(new FieldError("inspector_name", "is required"));
		} else if (item.inspectorName().length() > MAX_NAME_LENGTH) {
			errors.add(new FieldError("inspector_name", "must be at most " + MAX_NAME_LENGTH + " characters"));
		} else if (InspectionValidator.hasControlChar(item.inspectorName())) {
			errors.add(new FieldError("inspector_name", "must not contain control characters"));
		}
		if (item.hasKey() == null) {
			errors.add(new FieldError("has_key", "is required"));
		}
		if (!isDeviceStatus(item.status())) {
			errors.add(new FieldError("status", "must be DRAFT or SUBMITTED"));
		}

		List<ItemRequest> items = itemsOf(item);
		if (items.stream().anyMatch(Objects::isNull)) {
			errors.add(new FieldError("items", "must not contain null"));
			return errors;
		}
		if (item.hasKey() != null) {
			errors.addAll(validator.validateItems(item.hasKey(), items));
		}
		if ("SUBMITTED".equals(item.status())) {
			List<String> filled = new ArrayList<>();
			for (ItemRequest itemRequest : items) {
				filled.add(itemRequest.pointCode());
			}
			errors.addAll(validator.missingPoints(filled));
		}
		return errors;
	}

	// "Sama persis": vehicle_id, inspector_name, has_key, status, dan items (urutan item tidak penting).
	private boolean isIdentical(Inspection existing, SyncInspectionRequest item) {
		if (!Objects.equals(existing.vehicle.id, item.vehicleId())
				|| !Objects.equals(existing.inspectorName, item.inspectorName())
				|| item.hasKey() == null || existing.hasKey != item.hasKey()
				|| !isDeviceStatus(item.status())
				|| existing.status != effectiveStatus(existing.status, parseStatus(item.status()))) {
			return false;
		}
		List<ItemRequest> incoming = itemsOf(item);
		if (incoming.size() != existing.items.size() || incoming.stream().anyMatch(Objects::isNull)) {
			return false;
		}
		Map<String, List<Object>> serverItems = new HashMap<>();
		for (InspectionItem serverItem : existing.items) {
			serverItems.put(serverItem.pointCode, Arrays.asList(serverItem.condition.name(), serverItem.note,
					serverItem.photoRefs == null ? List.of() : serverItem.photoRefs));
		}
		Map<String, List<Object>> deviceItems = new HashMap<>();
		for (ItemRequest deviceItem : incoming) {
			deviceItems.put(deviceItem.pointCode(), Arrays.asList(deviceItem.condition(), deviceItem.note(),
					deviceItem.photoRefs() == null ? List.of() : deviceItem.photoRefs()));
		}
		return serverItems.equals(deviceItems);
	}

	// Perangkat hanya boleh mengirim DRAFT atau SUBMITTED; nilai lain tidak pernah DUPLICATE, selalu REJECTED.
	private static boolean isDeviceStatus(String status) {
		return "DRAFT".equals(status) || "SUBMITTED".equals(status);
	}

	// Untuk inspeksi RECHECK, DRAFT dari perangkat berarti "simpan perubahan tanpa submit":
	// status server tetap RECHECK (RECHECK -> DRAFT bukan transisi sah di R4).
	private static InspectionStatus effectiveStatus(InspectionStatus server, InspectionStatus requested) {
		if (server == InspectionStatus.RECHECK && requested == InspectionStatus.DRAFT) {
			return InspectionStatus.RECHECK;
		}
		return requested;
	}

	private List<ItemRequest> itemsOf(SyncInspectionRequest item) {
		return item.items() == null ? List.of() : item.items();
	}

	private UUID parseClientId(String value) {
		if (value == null) {
			return null;
		}
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private InspectionStatus parseStatus(String value) {
		if (value == null) {
			return null;
		}
		try {
			return InspectionStatus.valueOf(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	// R7: setiap hasil sync dicatat, kecuali DUPLICATE. Actor-nya adalah device_id.
	// Ditulis di dalam transaksi, jadi kalau MongoDB gagal, perubahan di PostgreSQL ikut dibatalkan.
	private void audit(UUID inspectionId, String action, String fromStatus, String toStatus, String deviceId,
			SyncInspectionRequest item, Integer serverVersion, List<FieldError> errors) {
		Map<String, Object> meta = new HashMap<>();
		meta.put("client_id", item == null ? null : item.clientId());
		meta.put("device_id", deviceId);
		if (item != null && item.baseVersion() != null) {
			meta.put("base_version", item.baseVersion());
		}
		if (serverVersion != null) {
			meta.put("server_version", serverVersion);
		}
		if (!errors.isEmpty()) {
			List<String> messages = new ArrayList<>();
			for (FieldError error : errors) {
				messages.add(error.field() + ": " + error.reason());
			}
			meta.put("errors", messages);
		}
		auditService.record(inspectionId, action, fromStatus, toStatus, deviceId, meta);
	}
}
