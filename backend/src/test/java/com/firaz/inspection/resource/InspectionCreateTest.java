package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;

@QuarkusTest
class InspectionCreateTest {

	private ValidatableResponse post(String body) {
		return given().contentType("application/json").body(body).post("/api/v1/inspections").then();
	}

	@Test
	void createsDraftWithoutItems() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"Rina\",\"has_key\":true}")
				.statusCode(201)
				.contentType("application/json")
				.body("success", is(true))
				.body("message", is("Inspection created successfully"))
				.body("data.id", matchesPattern("[0-9a-f\\-]{36}"))
				.body("data.vehicle_id", is(1))
				.body("data.inspector_name", is("Rina"))
				.body("data.has_key", is(true))
				.body("data.status", is("DRAFT"))
				.body("data.version", is(1))
				.body("data.client_id", nullValue())
				.body("data.items", hasSize(0))
				.body("data.created_at", notNullValue())
				.body("data.updated_at", notNullValue());
	}

	@Test
	void createsWithItems() {
		post("{\"vehicle_id\":2,\"inspector_name\":\"Budi\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"GOOD\"},"
				+ "{\"point_code\":\"EXT_REAR\",\"condition\":\"MAJOR_DAMAGE\",\"note\":\"dent\",\"photo_refs\":[\"a.jpg\",\"b.jpg\"]}]}")
				.statusCode(201)
				.body("data.items", hasSize(2))
				.body("data.items[1].point_code", is("EXT_REAR"))
				.body("data.items[1].photo_refs", contains("a.jpg", "b.jpg"))
				.body("data.items[0].photo_refs", hasSize(0));
	}

	@Test
	void nullItemIsA400NotA500() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":[null]}")
				.statusCode(400)
				.body("errors[0].field", is("items[0]"))
				.body("errors[0].reason", is("must not be null"));
	}

	@Test
	void nulCharacterIsA400NotA500() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\\u0000Y\",\"has_key\":true}")
				.statusCode(400)
				.body("errors[0].field", is("inspector_name"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"Rina\\nAPPROVED\",\"has_key\":true}")
				.statusCode(400)
				.body("errors[0].field", is("inspector_name"))
				.body("errors[0].reason", is("must not contain control characters"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"Siti Nur'aini Ñoño 李明\",\"has_key\":true}")
				.statusCode(201);

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"GOOD\",\"note\":\"a\\u0000b\"}]}")
				.statusCode(400)
				.body("errors[0].field", is("items.EXT_FRONT"))
				.body("errors[0].reason", containsString("NUL"));
	}

	@Test
	void r3BlankPhotoRefDoesNotCountAsPhoto() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"MAJOR_DAMAGE\",\"photo_refs\":[\"\"]}]}")
				.statusCode(400)
				.body("errors.field", contains("items.EXT_FRONT"))
				.body("errors[0].reason", containsString("must not be blank"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"MAJOR_DAMAGE\",\"photo_refs\":[null]}]}")
				.statusCode(400)
				.body("errors[0].field", is("items.EXT_FRONT"));
	}

	@Test
	void unknownVehicleReturns404() {
		post("{\"vehicle_id\":999,\"inspector_name\":\"X\",\"has_key\":true}")
				.statusCode(404)
				.body("success", is(false))
				.body("message", is("Vehicle not found"));
	}

	@Test
	void r1RejectsUnknownPointAndBadCondition() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"SALAH\",\"condition\":\"GOOD\"},"
				+ "{\"point_code\":\"EXT_ROOF\",\"condition\":\"RUSAK\"}]}")
				.statusCode(400)
				.body("success", is(false))
				.body("errors", hasSize(2))
				.body("errors.field", containsInAnyOrder("items.SALAH", "items.EXT_ROOF"));
	}

	@Test
	void rejectsDuplicatePointCode() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"EXT_ROOF\",\"condition\":\"GOOD\"},"
				+ "{\"point_code\":\"EXT_ROOF\",\"condition\":\"GOOD\"}]}")
				.statusCode(400)
				.body("errors[0].field", is("items.EXT_ROOF"))
				.body("errors[0].reason", is("duplicate point_code"));
	}

	@Test
	void r2EngineMustBeNotInspectableWithoutKey() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":false,\"items\":["
				+ "{\"point_code\":\"ENG_BAY\",\"condition\":\"GOOD\"}]}")
				.statusCode(400)
				.body("errors[0].field", is("items.ENG_BAY"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":false,\"items\":["
				+ "{\"point_code\":\"ENG_BAY\",\"condition\":\"NOT_INSPECTABLE\",\"note\":\"no key\"}]}")
				.statusCode(201);

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":false,\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"GOOD\"}]}")
				.statusCode(201);
	}

	@Test
	void r3NotInspectableNeedsNoteAndMajorDamageNeedsPhoto() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"INT_TRUNK\",\"condition\":\"NOT_INSPECTABLE\"}]}")
				.statusCode(400)
				.body("errors[0].reason", containsString("note is required"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"INT_TRUNK\",\"condition\":\"MAJOR_DAMAGE\"}]}")
				.statusCode(400)
				.body("errors[0].reason", containsString("photo_refs"));

		post("{\"vehicle_id\":1,\"inspector_name\":\"X\",\"has_key\":true,\"items\":["
				+ "{\"point_code\":\"INT_TRUNK\",\"condition\":\"MAJOR_DAMAGE\",\"photo_refs\":[\"p.jpg\"]}]}")
				.statusCode(201);
	}

	@Test
	void missingRequiredFieldsReturnFieldErrors() {
		post("{}")
				.statusCode(400)
				.body("success", is(false))
				.body("message", is("Validation failed"))
				.body("errors.field", containsInAnyOrder("vehicle_id", "inspector_name", "has_key"))
				.body("violations", nullValue());
	}

	@Test
	void rejectsTooLongInspectorName() {
		post("{\"vehicle_id\":1,\"inspector_name\":\"" + "a".repeat(101) + "\",\"has_key\":true}")
				.statusCode(400)
				.body("errors[0].field", is("inspector_name"));
	}

	@Test
	void brokenJsonAndEmptyBodyReturnErrorEnvelope() {
		post("{not json").statusCode(400).body("success", is(false));
		given().contentType("application/json").post("/api/v1/inspections").then()
				.statusCode(400).body("success", is(false));
	}
}
