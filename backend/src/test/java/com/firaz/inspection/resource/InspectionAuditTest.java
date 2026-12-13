package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class InspectionAuditTest {

	private static final String EMPTY_INSPECTION = "{\"vehicle_id\":3,\"inspector_name\":\"Rina\",\"has_key\":true}";

	private String create() {
		return given().contentType("application/json").body(EMPTY_INSPECTION)
				.post("/api/v1/inspections").then().statusCode(201).extract().path("data.id");
	}

	@Test
	void e8ReturnsAuditInOrderWithSnakeCaseFields() {
		// 14 titik terisi, supaya lolos R5 saat pindah ke SUBMITTED.
		String id = createComplete();
		transition(id, "SUBMITTED", "rina", "siap dicek");
		transition(id, "RECHECK", "supervisor", null);

		given().get("/api/v1/inspections/" + id + "/audit").then()
				.statusCode(200)
				.body("success", is(true))
				.body("data", hasSize(2))
				.body("data[0].inspection_id", is(id))
				.body("data[0].action", is("STATUS_CHANGE"))
				.body("data[0].from_status", is("DRAFT"))
				.body("data[0].to_status", is("SUBMITTED"))
				.body("data[0].actor", is("rina"))
				.body("data[0].meta.note", is("siap dicek"))
				.body("data[0].at", notNullValue())
				.body("data[1].from_status", is("SUBMITTED"))
				.body("data[1].to_status", is("RECHECK"))
				.body("data[1].actor", is("supervisor"));
	}

	@Test
	void e8InspectionWithoutChangesHasEmptyAuditList() {
		String id = create();

		given().get("/api/v1/inspections/" + id + "/audit").then()
				.statusCode(200)
				.body("data", hasSize(0));
	}

	@Test
	void e8UnknownInspectionReturns404() {
		given().get("/api/v1/inspections/" + UUID.randomUUID() + "/audit").then()
				.statusCode(404)
				.body("success", is(false))
				.body("message", is("Inspection not found"))
				.body("data", nullValue());
	}

	private String createComplete() {
		String[] points = { "EXT_FRONT", "EXT_FRONT_RIGHT", "EXT_REAR_RIGHT", "EXT_REAR", "EXT_REAR_LEFT",
				"EXT_FRONT_LEFT", "EXT_ROOF", "INT_DRIVER_AREA", "INT_FRONT_PASSENGER", "INT_REAR_DRIVER_SIDE",
				"INT_REAR_PASSENGER_SIDE", "INT_TRUNK", "ENG_STARTUP", "ENG_BAY" };
		StringBuilder items = new StringBuilder();
		for (int i = 0; i < points.length; i++) {
			if (i > 0) {
				items.append(",");
			}
			items.append("{\"point_code\":\"").append(points[i]).append("\",\"condition\":\"GOOD\"}");
		}
		String body = "{\"vehicle_id\":3,\"inspector_name\":\"Rina\",\"has_key\":true,\"items\":[" + items + "]}";
		return given().contentType("application/json").body(body)
				.post("/api/v1/inspections").then().statusCode(201).extract().path("data.id");
	}

	private void transition(String id, String to, String actor, String note) {
		String noteJson = note == null ? "" : ",\"note\":\"" + note + "\"";
		given().contentType("application/json")
				.body("{\"to\":\"" + to + "\",\"actor\":\"" + actor + "\"" + noteJson + "}")
				.post("/api/v1/inspections/" + id + "/transition").then().statusCode(200);
	}
}
