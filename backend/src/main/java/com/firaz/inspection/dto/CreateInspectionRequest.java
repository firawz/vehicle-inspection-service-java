package com.firaz.inspection.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateInspectionRequest(
		@NotNull Long vehicleId,
		@NotBlank @Size(max = 100) @Pattern(regexp = "[^\\p{Cntrl}]*", message = "must not contain control characters") String inspectorName,
		@NotNull Boolean hasKey,
		List<ItemRequest> items) {
}
