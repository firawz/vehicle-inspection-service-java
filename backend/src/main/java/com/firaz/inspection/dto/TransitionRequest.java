package com.firaz.inspection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TransitionRequest(
		@NotBlank String to,
		@Size(max = 100) String actor,
		@Size(max = 500) String note) {
}
