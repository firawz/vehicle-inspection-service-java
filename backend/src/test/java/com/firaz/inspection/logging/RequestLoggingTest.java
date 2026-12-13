package com.firaz.inspection.logging;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class RequestLoggingTest {

	private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

	@Test
	void generatesAnIdWhenTheClientSendsNone() {
		given().get("/api/v1/vehicles").then()
				.statusCode(200)
				.header("X-Request-Id", matchesPattern(UUID_PATTERN));
	}

	@Test
	void echoesASafeClientId() {
		given().header("X-Request-Id", "tablet-07.req_42").get("/api/v1/vehicles").then()
				.statusCode(200)
				.header("X-Request-Id", org.hamcrest.Matchers.is("tablet-07.req_42"));
	}

	@Test
	void replacesAnUnsafeClientIdWithAGeneratedOne() {
		given().header("X-Request-Id", "bad id; with spaces").get("/api/v1/vehicles").then()
				.statusCode(200)
				.header("X-Request-Id", matchesPattern(UUID_PATTERN));
	}

	@Test
	void errorAndNotFoundResponsesAlsoCarryTheId() {
		given().get("/api/v1/inspections/00000000-0000-0000-0000-000000000000").then()
				.statusCode(404)
				.header("X-Request-Id", matchesPattern(UUID_PATTERN));
		given().get("/tidak/ada/endpoint").then()
				.statusCode(404)
				.header("X-Request-Id", matchesPattern(UUID_PATTERN));
	}

	@Test
	void unexpectedErrorLogLineNamesTheRequestIdReturnedToTheClient() {
		List<String> messages = new CopyOnWriteArrayList<>();
		Handler handler = new Handler() {
			@Override
			public void publish(LogRecord record) {
				if (record.getLoggerName() != null && record.getLoggerName().endsWith("UnexpectedExceptionMapper")) {
					messages.add(record.getMessage());
				}
			}

			@Override
			public void flush() {
			}

			@Override
			public void close() {
			}
		};
		Logger root = Logger.getLogger("");
		root.addHandler(handler);
		try {
			String id = given().header("X-Request-Id", "boom-123").get("/test-boom/500").then()
					.statusCode(500)
					.extract().header("X-Request-Id");

			assertEquals("boom-123", id);
			assertFalse(messages.isEmpty());
			assertTrue(messages.get(0).contains("boom-123"), messages.get(0));
			assertNotEquals("", id);
		} finally {
			root.removeHandler(handler);
		}
	}
}
