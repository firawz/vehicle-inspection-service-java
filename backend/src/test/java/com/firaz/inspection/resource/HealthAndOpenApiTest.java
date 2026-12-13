package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class HealthAndOpenApiTest {

	@Test
	void readinessChecksBothPostgresqlAndMongodb() {
		given().get("/q/health/ready").then()
				.statusCode(200)
				.body("status", is("UP"))
				.body("checks.name", hasItem(containsString("Database")))
				.body("checks.name", hasItem(containsString("MongoDB")));
	}

	@Test
	void openApiListsEveryEndpointWithTheStatusCodesWeReturn() {
		given().accept("application/json").get("/q/openapi").then()
				.statusCode(200)
				.body("paths.'/api/v1/vehicles'.get", notNullValue())
				.body("paths.'/api/v1/inspections'.post.responses.'201'.content.'application/json'.schema.'$ref'",
						endsWith("EnvelopeInspectionDto"))
				.body("paths.'/api/v1/inspections/{id}'.get", notNullValue())
				.body("paths.'/api/v1/inspections/{id}'.put.responses.'409'", notNullValue())
				.body("paths.'/api/v1/inspections/{id}/transition'.post.responses.'409'", notNullValue())
				.body("paths.'/api/v1/inspections/{id}/audit'.get", notNullValue());
	}

	@Test
	void openApiSchemasUseSnakeCaseLikeTheRealJson() {
		given().accept("application/json").get("/q/openapi").then()
				.statusCode(200)
				.body("components.schemas.VehicleDto.properties.plate_number", notNullValue())
				.body("components.schemas.InspectionDto.properties.inspector_name", notNullValue())
				.body("components.schemas.AuditDto.properties.from_status", notNullValue());
	}
}
