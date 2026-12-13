package com.firaz.inspection.error;

import java.util.List;

import com.firaz.inspection.dto.FieldError;

public class ApiException extends RuntimeException {

	private final int status;
	private final List<FieldError> errors;

	public ApiException(int status, String message, List<FieldError> errors) {
		super(message);
		this.status = status;
		this.errors = errors;
	}

	public static ApiException badRequest(String message, List<FieldError> errors) {
		return new ApiException(400, message, errors);
	}

	public static ApiException notFound(String message) {
		return new ApiException(404, message, List.of());
	}

	public static ApiException conflict(String message, List<FieldError> errors) {
		return new ApiException(409, message, errors);
	}

	public int getStatus() {
		return status;
	}

	public List<FieldError> getErrors() {
		return errors;
	}
}
