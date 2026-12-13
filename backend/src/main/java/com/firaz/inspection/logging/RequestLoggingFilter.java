package com.firaz.inspection.logging;

import java.util.UUID;
import java.util.regex.Pattern;

import org.jboss.logging.Logger;
import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;

// System Request Logger 
public class RequestLoggingFilter {

	public static final String HEADER = "X-Request-Id";
	public static final String MDC_KEY = "request_id";

	private static final String ID_PROPERTY = "request.id";
	private static final String START_PROPERTY = "request.start";
	// Hanya karakter aman: id dari klien masuk ke log, jadi spasi, baris baru, dan simbol lain ditolak.
	private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
	private static final Logger LOG = Logger.getLogger("http.access");

	@ServerRequestFilter
	public void start(ContainerRequestContext request) {
		String id = idFor(request);
		request.setProperty(START_PROPERTY, System.nanoTime());
		MDC.put(MDC_KEY, id);
	}

	@ServerResponseFilter
	public void end(ContainerRequestContext request, ContainerResponseContext response) {
		String id = idFor(request);
		response.getHeaders().putSingle(HEADER, id);

		Object start = request.getProperty(START_PROPERTY);
		long millis = start == null ? 0 : (System.nanoTime() - (Long) start) / 1_000_000;
		MDC.put(MDC_KEY, id);
		MDC.put("http_method", request.getMethod());
		MDC.put("http_path", "/" + request.getUriInfo().getPath());
		MDC.put("http_status", response.getStatus());
		MDC.put("duration_ms", millis);
		try {
			LOG.infof("%s /%s -> %d (%d ms)", request.getMethod(), request.getUriInfo().getPath(),
					response.getStatus(), millis);
		} finally {
			MDC.remove("http_method");
			MDC.remove("http_path");
			MDC.remove("http_status");
			MDC.remove("duration_ms");
			MDC.remove(MDC_KEY);
		}
	}

	private String idFor(ContainerRequestContext request) {
		Object existing = request.getProperty(ID_PROPERTY);
		if (existing != null) {
			return (String) existing;
		}
		String fromClient = request.getHeaderString(HEADER);
		String id = fromClient != null && SAFE_ID.matcher(fromClient).matches() ? fromClient : UUID.randomUUID().toString();
		request.setProperty(ID_PROPERTY, id);
		return id;
	}
}
