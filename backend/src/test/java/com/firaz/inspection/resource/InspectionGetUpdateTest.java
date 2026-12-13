package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

@QuarkusTest
class InspectionGetUpdateTest {

	private static final String NEW_INSPECTION = "{\"vehicle_id\":4,\"inspector_name\":\"Rina\",\"has_key\":true,\"items\":["
			+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"GOOD\"},"
			+ "{\"point_code\":\"ENG_BAY\",\"condition\":\"MINOR_DAMAGE\",\"note\":\"oli rembes\"}]}";

	@Inject
	EntityManager em;

	private String create() {
		return given().contentType("application/json").body(NEW_INSPECTION)
				.post("/api/v1/inspections").then().statusCode(201).extract().path("data.id");
	}

	private ValidatableResponse put(String id, String body) {
		return given().contentType("application/json").body(body).put("/api/v1/inspections/" + id).then();
	}

	// Ubah status langsung di database, supaya tes R6 tidak bergantung pada endpoint transisi.
	@Transactional
	void setStatus(String id, String status) {
		em.createNativeQuery("update inspection set status = '" + status + "' where id = cast('" + id + "' as uuid)")
				.executeUpdate();
	}

	@Test
	void e4ReturnsInspectionWithItemsInOrder() {
		String id = create();
		given().get("/api/v1/inspections/" + id).then()
				.statusCode(200)
				.contentType("application/json")
				.body("success", is(true))
				.body("data.id", is(id))
				.body("data.vehicle_id", is(4))
				.body("data.status", is("DRAFT"))
				.body("data.version", is(1))
				.body("data.items", hasSize(2))
				.body("data.items[0].point_code", is("EXT_FRONT"))
				.body("data.items[1].point_code", is("ENG_BAY"));
	}

	@Test
	void e4UnknownOrMalformedIdReturns404() {
		given().get("/api/v1/inspections/" + UUID.randomUUID()).then()
				.statusCode(404)
				.body("success", is(false))
				.body("message", is("Inspection not found"));
		given().get("/api/v1/inspections/bukan-uuid").then()
				.statusCode(404)
				.body("success", is(false));
	}

	@Test
	void e3ReplacesItemsAndBumpsVersion() {
		String id = create();
		put(id, "{\"version\":1,\"inspector_name\":\"Budi\",\"items\":["
				+ "{\"point_code\":\"EXT_FRONT\",\"condition\":\"MINOR_DAMAGE\",\"note\":\"lecet\"}]}")
				.statusCode(200)
				.body("data.version", is(2))
				.body("data.inspector_name", is("Budi"))
				.body("data.has_key", is(true))
				.body("data.items", hasSize(1))
				.body("data.items[0].condition", is("MINOR_DAMAGE"));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.version", is(2))
				.body("data.items", hasSize(1))
				.body("data.vehicle_id", is(4));
	}

	@Test
	void e3WithoutItemsKeepsItemsAndEmptyListClearsThem() {
		String id = create();
		put(id, "{\"version\":1,\"inspector_name\":\"Cici\"}")
				.statusCode(200)
				.body("data.version", is(2))
				.body("data.items", hasSize(2));
		put(id, "{\"version\":2,\"items\":[]}")
				.statusCode(200)
				.body("data.items", hasSize(0));
	}

	@Test
	void r6StaleVersionReturns409AndChangesNothing() {
		String id = create();
		put(id, "{\"version\":1}").statusCode(200);

		put(id, "{\"version\":1,\"inspector_name\":\"X\"}")
				.statusCode(409)
				.body("success", is(false))
				.body("message", is("Stale version"))
				.body("errors[0].field", is("version"));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.version", is(2))
				.body("data.inspector_name", is("Rina"));
	}

	@Test
	void r6OnlyDraftAndRecheckCanBeChanged() {
		String id = create();

		setStatus(id, "SUBMITTED");
		put(id, "{\"version\":1}").statusCode(409).body("message", is("Inspection cannot be modified"));

		setStatus(id, "APPROVED");
		put(id, "{\"version\":1}").statusCode(409).body("message", is("Inspection cannot be modified"));

		setStatus(id, "RECHECK");
		put(id, "{\"version\":1,\"inspector_name\":\"Dedi\"}").statusCode(200).body("data.version", is(2));
	}

	@Test
	void e3ValidatesBodyAndKeepsVersionOnFailure() {
		String id = create();
		put(id, "{\"version\":1,\"items\":[{\"point_code\":\"SALAH\",\"condition\":\"GOOD\"}]}")
				.statusCode(400).body("errors[0].field", is("items.SALAH"));
		put(id, "{\"version\":1,\"has_key\":false}")
				.statusCode(400).body("errors[0].field", is("items.ENG_BAY"));
		put(id, "{\"version\":1,\"inspector_name\":\"  \"}")
				.statusCode(400).body("errors[0].field", is("inspector_name"));
		put(id, "{}")
				.statusCode(400).body("errors[0].field", is("version"));

		given().get("/api/v1/inspections/" + id).then().body("data.version", is(1));
	}

	@Test
	void e3UnknownIdReturns404() {
		put(UUID.randomUUID().toString(), "{\"version\":1}").statusCode(404);
	}

	@Test
	void concurrentUpdatesWithSameVersionOnlyOneSucceeds() throws Exception {
		String id = create();
		int threads = 8;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Integer>> statuses = new ArrayList<>();

		for (int i = 0; i < threads; i++) {
			String name = "T" + i;
			statuses.add(pool.submit(() -> {
				start.await();
				return given().contentType("application/json")
						.body("{\"version\":1,\"inspector_name\":\"" + name + "\"}")
						.put("/api/v1/inspections/" + id)
						.statusCode();
			}));
		}
		start.countDown();

		int ok = 0;
		int conflict = 0;
		for (Future<Integer> status : statuses) {
			int code = status.get(30, TimeUnit.SECONDS);
			if (code == 200) {
				ok++;
			} else if (code == 409) {
				conflict++;
			}
		}
		pool.shutdown();

		Assertions.assertEquals(1, ok);
		Assertions.assertEquals(threads - 1, conflict);
		given().get("/api/v1/inspections/" + id).then().body("data.version", is(2));
	}
}
