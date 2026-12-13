package com.firaz.inspection.error;

import java.util.List;

import com.firaz.inspection.dto.FieldError;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

// Endpoint khusus tes, hanya ada di test classpath. Dipakai untuk memancing tiap jenis error.
@Path("/test-boom")
public class BoomResource {

	@GET
	@Path("/404")
	public String notFound() {
		throw ApiException.notFound("Vehicle not found");
	}

	@GET
	@Path("/400")
	public String badRequest() {
		throw ApiException.badRequest("Validation failed",
				List.of(new FieldError("items.EXT_FRONT", "invalid condition")));
	}

	@GET
	@Path("/409")
	public String conflict() {
		throw ApiException.conflict("Illegal transition",
				List.of(new FieldError("to", "DRAFT cannot move to APPROVED")));
	}

	@GET
	@Path("/500")
	public String unexpected() {
		throw new IllegalStateException("secret internal detail");
	}
}
