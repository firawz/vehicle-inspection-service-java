package com.firaz.inspection.error;

import java.util.List;

import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import com.firaz.inspection.dto.ErrorEnvelope;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Exception> {

	private static final Logger LOG = Logger.getLogger(UnexpectedExceptionMapper.class);

	@Override
	public Response toResponse(Exception e) {
		if (e instanceof WebApplicationException) {
			WebApplicationException web = (WebApplicationException) e;
			int status = web.getResponse().getStatus();
			return Response.status(status)
					.type(MediaType.APPLICATION_JSON)
					.entity(ErrorEnvelope.of(web.getResponse().getStatusInfo().getReasonPhrase(), List.of()))
					.build();
		}
		LOG.errorf(e, "Unexpected error (request_id=%s)", MDC.get("request_id"));
		return Response.status(500)
				.type(MediaType.APPLICATION_JSON)
				.entity(ErrorEnvelope.of("Internal server error", List.of()))
				.build();
	}
}
