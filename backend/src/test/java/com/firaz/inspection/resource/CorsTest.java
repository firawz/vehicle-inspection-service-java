package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class CorsTest {

	private static final String SOME_INSPECTION = "/api/v1/inspections/00000000-0000-0000-0000-000000000000";

	@Test
	void preflightFromViteDevServerIsAllowed() {
		given()
				.header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "PUT")
				.header("Access-Control-Request-Headers", "content-type")
				.when().options(SOME_INSPECTION)
				.then()
				.statusCode(200)
				.header("Access-Control-Allow-Origin", is("http://localhost:5173"));
	}

	@Test
	void preflightFromUnknownOriginGetsNoAllowOrigin() {
		given()
				.header("Origin", "http://evil.example")
				.header("Access-Control-Request-Method", "PUT")
				.when().options(SOME_INSPECTION)
				.then()
				.header("Access-Control-Allow-Origin", nullValue());
	}
}
