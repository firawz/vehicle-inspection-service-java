package com.firaz.inspection.dto;

import java.util.List;

public record ErrorEnvelope(boolean success, String message, List<FieldError> errors) {

	public static ErrorEnvelope of(String message, List<FieldError> errors) {
		return new ErrorEnvelope(false, message, errors);
	}
}
