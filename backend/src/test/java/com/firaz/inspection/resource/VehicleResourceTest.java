package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class VehicleResourceTest {

	@Test
	void listsTwentyVehiclesInIdOrderWithSnakeCaseFields() {
		given().get("/api/v1/vehicles").then()
				.statusCode(200)
				.contentType("application/json")
				.body("success", is(true))
				.body("message", is("Vehicles retrieved successfully"))
				.body("data", hasSize(20))
				.body("data[0].id", is(1))
				.body("data[0].plate_number", is("B 1001 TST"))
				.body("data[0].plateNumber", nullValue())
				.body("data[0].type", is("CAR"))
				.body("data[19].id", is(20));
	}
}
