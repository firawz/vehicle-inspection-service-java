package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.firaz.inspection.dto.AuditDto;
import com.firaz.inspection.service.AuditService;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;

@QuarkusTest
class InspectionTransitionTest {

	private static final List<String> ALL_POINTS = List.of(
			"EXT_FRONT", "EXT_FRONT_RIGHT", "EXT_REAR_RIGHT", "EXT_REAR", "EXT_REAR_LEFT", "EXT_FRONT_LEFT",
			"EXT_ROOF", "INT_DRIVER_AREA", "INT_FRONT_PASSENGER", "INT_REAR_DRIVER_SIDE",
			"INT_REAR_PASSENGER_SIDE", "INT_TRUNK", "ENG_STARTUP", "ENG_BAY");

	@Inject
	AuditService audit;

	private String create(int pointCount) {
		StringBuilder items = new StringBuilder();
		for (int i = 0; i < pointCount; i++) {
			if (i > 0) {
				items.append(",");
			}
			items.append("{\"point_code\":\"").append(ALL_POINTS.get(i)).append("\",\"condition\":\"GOOD\"}");
		}
		String body = "{\"vehicle_id\":7,\"inspector_name\":\"Rina\",\"has_key\":true,\"items\":[" + items + "]}";
		return given().contentType("application/json").body(body)
				.post("/api/v1/inspections").then().statusCode(201).extract().path("data.id");
	}

	private ValidatableResponse transition(String id, String to) {
		String body = "{\"to\":\"" + to + "\",\"actor\":\"supervisor\",\"note\":\"catatan\"}";
		return given().contentType("application/json").body(body)
				.post("/api/v1/inspections/" + id + "/transition").then();
	}

	@Test
	void draftToSubmittedBumpsVersionAndWritesAudit() {
		String id = create(14);

		given().contentType("application/json")
				.body("{\"to\":\"SUBMITTED\",\"actor\":\"rina\",\"note\":\"siap dicek\"}")
				.post("/api/v1/inspections/" + id + "/transition").then()
				.statusCode(200)
				.body("success", is(true))
				.body("data.status", is("SUBMITTED"))
				.body("data.version", is(2));

		List<AuditDto> events = audit.findByInspection(UUID.fromString(id));
		assertEquals(1, events.size());
		assertEquals("STATUS_CHANGE", events.get(0).action());
		assertEquals("DRAFT", events.get(0).fromStatus());
		assertEquals("SUBMITTED", events.get(0).toStatus());
		assertEquals("rina", events.get(0).actor());
		assertEquals("siap dicek", events.get(0).meta().get("note"));
	}

	@Test
	void fullLifecycleFollowsR4AndKeepsEveryAuditEvent() {
		String id = create(14);
		transition(id, "SUBMITTED").statusCode(200).body("data.version", is(2));
		transition(id, "RECHECK").statusCode(200).body("data.version", is(3));
		transition(id, "SUBMITTED").statusCode(200).body("data.version", is(4));
		transition(id, "APPROVED").statusCode(200).body("data.status", is("APPROVED"));

		List<AuditDto> events = audit.findByInspection(UUID.fromString(id));
		assertEquals(4, events.size());
		assertEquals("SUBMITTED", events.get(0).toStatus());
		assertEquals("RECHECK", events.get(1).toStatus());
		assertEquals("RECHECK", events.get(2).fromStatus());
		assertEquals("SUBMITTED", events.get(2).toStatus());
		assertEquals("APPROVED", events.get(3).toStatus());
	}

	@Test
	void r4IllegalTransitionReturns409AndChangesNothing() {
		String id = create(14);

		transition(id, "APPROVED").statusCode(409)
				.body("success", is(false))
				.body("message", is("Illegal transition"))
				.body("errors[0].field", is("to"))
				.body("errors[0].reason", is("DRAFT cannot move to APPROVED"));
		transition(id, "DRAFT").statusCode(409);

		given().get("/api/v1/inspections/" + id).then()
				.body("data.status", is("DRAFT"))
				.body("data.version", is(1));
		assertEquals(0, audit.findByInspection(UUID.fromString(id)).size());
	}

	@Test
	void r4ApprovedIsFinal() {
		String id = create(14);
		transition(id, "SUBMITTED").statusCode(200);
		transition(id, "APPROVED").statusCode(200);

		transition(id, "RECHECK").statusCode(409).body("errors[0].reason", is("APPROVED cannot move to RECHECK"));
		transition(id, "SUBMITTED").statusCode(409);
	}

	@Test
	void r5ListsEveryMissingPointAndChangesNothing() {
		String id = create(2);

		transition(id, "SUBMITTED").statusCode(400)
				.body("success", is(false))
				.body("errors", hasSize(12))
				.body("errors.field", hasItem("items.EXT_REAR"))
				.body("errors.field", hasItem("items.ENG_BAY"));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.status", is("DRAFT"))
				.body("data.version", is(1));
		assertEquals(0, audit.findByInspection(UUID.fromString(id)).size());
	}

	@Test
	void unknownOrMissingToReturns400AndUnknownIdReturns404() {
		String id = create(14);

		transition(id, "BUKAN_STATUS").statusCode(400)
				.body("errors[0].field", is("to"));
		given().contentType("application/json").body("{\"actor\":\"x\"}")
				.post("/api/v1/inspections/" + id + "/transition").then()
				.statusCode(400)
				.body("errors[0].field", is("to"));
		transition(UUID.randomUUID().toString(), "SUBMITTED").statusCode(404);
	}

	@Test
	void parallelTransitionsOnlyOneWinsAndAuditIsWrittenOnce() throws Exception {
		String id = create(14);
		int threads = 6;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Integer>> results = new ArrayList<>();
		for (int i = 0; i < threads; i++) {
			results.add(pool.submit(() -> {
				start.await();
				return transition(id, "SUBMITTED").extract().statusCode();
			}));
		}
		start.countDown();

		int ok = 0;
		int conflict = 0;
		for (Future<Integer> result : results) {
			int status = result.get(30, TimeUnit.SECONDS);
			if (status == 200) {
				ok++;
			} else if (status == 409) {
				conflict++;
			}
		}
		pool.shutdown();

		assertEquals(1, ok);
		assertEquals(threads - 1, conflict);
		assertEquals(1, audit.findByInspection(UUID.fromString(id)).size());
		given().get("/api/v1/inspections/" + id).then().body("data.version", is(2));
	}
}
