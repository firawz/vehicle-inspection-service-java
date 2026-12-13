package com.firaz.inspection.dto;

import java.util.List;

public record SyncInspectionRequest(
		String clientId,
		Integer baseVersion,
		Long vehicleId,
		String inspectorName,
		Boolean hasKey,
		String status,
		List<ItemRequest> items) {
}
