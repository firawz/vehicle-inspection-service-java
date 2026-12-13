package com.firaz.inspection.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateInspectionRequest(
		@NotNull Integer version,
		@Size(max = 100) String inspectorName,
		Boolean hasKey,
		List<ItemRequest> items) {
}
