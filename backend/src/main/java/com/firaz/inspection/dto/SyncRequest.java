package com.firaz.inspection.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record SyncRequest(
		String deviceId,
		@NotNull List<SyncInspectionRequest> inspections) {
}
