package com.firaz.inspection.dto;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

// Hasil satu inspeksi di data.results[]. serverStatus hanya diisi untuk CONFLICT.
public record SyncResult(
		String clientId,
		String result,
		UUID inspectionId,
		Integer serverVersion,
		@JsonInclude(JsonInclude.Include.NON_NULL) String serverStatus,
		List<FieldError> errors) {

	public static SyncResult created(String clientId, UUID inspectionId, int version) {
		return new SyncResult(clientId, "CREATED", inspectionId, version, null, List.of());
	}

	public static SyncResult updated(String clientId, UUID inspectionId, int version) {
		return new SyncResult(clientId, "UPDATED", inspectionId, version, null, List.of());
	}

	public static SyncResult duplicate(String clientId, UUID inspectionId, int version) {
		return new SyncResult(clientId, "DUPLICATE", inspectionId, version, null, List.of());
	}

	public static SyncResult conflict(String clientId, UUID inspectionId, int version, String status) {
		return new SyncResult(clientId, "CONFLICT", inspectionId, version, status, List.of());
	}

	// inspectionId dan serverVersion kosong kalau inspeksinya belum pernah ada di server.
	public static SyncResult rejected(String clientId, UUID inspectionId, Integer version, List<FieldError> errors) {
		return new SyncResult(clientId, "REJECTED", inspectionId, version, null, errors);
	}
}
