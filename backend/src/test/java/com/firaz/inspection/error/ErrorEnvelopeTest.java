package com.firaz.inspection.error;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ErrorEnvelopeTest {

	@Test
	void apiExceptionBecomesEnvelopeWithItsStatus() {
		given().get("/test-boom/404").then()
				.statusCode(404)
				.contentType("application/json")
				.body("success", is(false))
				.body("message", is("Vehicle not found"))
				.body("errors", hasSize(0))
				.body("data", nullValue());

		given().get("/test-boom/400").then()
				.statusCode(400)
				.body("errors[0].field", is("items.EXT_FRONT"))
				.body("errors[0].reason", is("invalid condition"));

		given().get("/test-boom/409").then()
				.statusCode(409)
				.body("message", is("Illegal transition"))
				.body("errors[0].field", is("to"));
	}

	@Test
	void unexpectedErrorHidesInternalDetails() {
		given().get("/test-boom/500").then()
				.statusCode(500)
				.body("success", is(false))
				.body("message", is("Internal server error"))
				.body("message", not(containsString("secret")));
	}

	@Test
	void frameworkErrorsUseTheSameEnvelope() {
		given().get("/api/v1/does-not-exist").then()
				.statusCode(404)
				.contentType("application/json")
				.body("success", is(false));

		given().post("/api/v1/vehicles").then()
				.statusCode(405)
				.body("success", is(false));
	}
}
