package com.firaz.inspection.error;

import java.util.ArrayList;
import java.util.List;

import com.firaz.inspection.dto.ErrorEnvelope;
import com.firaz.inspection.dto.FieldError;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

	@Override
	public Response toResponse(ConstraintViolationException e) {
		List<FieldError> errors = new ArrayList<>();
		for (ConstraintViolation<?> violation : e.getConstraintViolations()) {
			errors.add(new FieldError(fieldName(violation.getPropertyPath()), violation.getMessage()));
		}
		return Response.status(400)
				.type(MediaType.APPLICATION_JSON)
				.entity(ErrorEnvelope.of("Validation failed", errors))
				.build();
	}

	// Path berbentuk "create.request.inspectorName". Ambil bagian terakhir, lalu ubah ke snake_case.
	private String fieldName(Path path) {
		String last = "";
		for (Path.Node node : path) {
			last = node.getName();
		}
		return last.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
	}
}
