package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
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

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;

// Skenario S1 sampai S5 dari soal. Tes yang menghitung jumlah data memakai kendaraan sendiri (11 sampai 17).
@QuarkusTest
class InspectionSyncTest {

	private static final List<String> ALL_POINTS = List.of(
			"EXT_FRONT", "EXT_FRONT_RIGHT", "EXT_REAR_RIGHT", "EXT_REAR", "EXT_REAR_LEFT", "EXT_FRONT_LEFT",
			"EXT_ROOF", "INT_DRIVER_AREA", "INT_FRONT_PASSENGER", "INT_REAR_DRIVER_SIDE",
			"INT_REAR_PASSENGER_SIDE", "INT_TRUNK", "ENG_STARTUP", "ENG_BAY");

	private static String items(int pointCount) {
		StringBuilder items = new StringBuilder();
		for (int i = 0; i < pointCount; i++) {
			if (i > 0) {
				items.append(",");
			}
			items.append("{\"point_code\":\"").append(ALL_POINTS.get(i)).append("\",\"condition\":\"GOOD\"}");
		}
		return items.toString();
	}

	private static String inspection(String clientId, String baseVersion, int vehicleId, String inspector,
			String status, String itemsJson) {
		return "{\"client_id\":\"" + clientId + "\",\"base_version\":" + baseVersion + ",\"vehicle_id\":" + vehicleId
				+ ",\"inspector_name\":\"" + inspector + "\",\"has_key\":true,\"status\":\"" + status
				+ "\",\"items\":[" + itemsJson + "]}";
	}

	private static String batch(String... inspections) {
		return "{\"device_id\":\"tablet-07\",\"inspections\":[" + String.join(",", inspections) + "]}";
	}

	private ValidatableResponse sync(String body) {
		return given().contentType("application/json").body(body).post("/api/v1/inspections/sync").then();
	}

	private int vehicleTotal(int vehicleId) {
		return given().get("/api/v1/inspections?vehicle_id=" + vehicleId).then().extract().path("meta.total");
	}

	private ValidatableResponse audit(String inspectionId) {
		return given().get("/api/v1/inspections/" + inspectionId + "/audit").then();
	}

	@Test
	void s1NewClientIdIsCreatedWithVersionOneAndAudited() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 17, "Rina", "SUBMITTED", items(14))))
				.statusCode(200)
				.body("success", is(true))
				.body("data.results", hasSize(1))
				.body("data.results[0].client_id", is(clientId))
				.body("data.results[0].result", is("CREATED"))
				.body("data.results[0].server_version", is(1))
				.body("data.results[0].errors", hasSize(0))
				.body("data.results[0].server_status", nullValue())
				.extract().path("data.results[0].inspection_id");

		given().get("/api/v1/inspections/" + id).then()
				.body("data.status", is("SUBMITTED"))
				.body("data.client_id", is(clientId))
				.body("data.items", hasSize(14));
		audit(id).body("data", hasSize(1))
				.body("data[0].action", is("SYNC_CREATED"))
				.body("data[0].to_status", is("SUBMITTED"))
				.body("data[0].actor", is("tablet-07"));
	}

	@Test
	void s2SendingTheSameBatchAgainIsDuplicateWithNoNewRowAndNoNewAudit() {
		String clientId = UUID.randomUUID().toString();
		String body = batch(inspection(clientId, "null", 17, "Rina", "DRAFT", items(3)));

		String id = sync(body).statusCode(200)
				.body("data.results[0].result", is("CREATED"))
				.extract().path("data.results[0].inspection_id");
		int totalAfterFirst = vehicleTotal(17);

		sync(body).statusCode(200)
				.body("data.results[0].result", is("DUPLICATE"))
				.body("data.results[0].inspection_id", is(id))
				.body("data.results[0].server_version", is(1));
		sync(body).statusCode(200).body("data.results[0].result", is("DUPLICATE"));

		assertEquals(totalAfterFirst, vehicleTotal(17));
		audit(id).body("data", hasSize(1));
	}

	@Test
	void s2ItemOrderDoesNotMatterForDuplicate() {
		String clientId = UUID.randomUUID().toString();
		String a = "{\"point_code\":\"EXT_FRONT\",\"condition\":\"GOOD\"}";
		String b = "{\"point_code\":\"EXT_REAR\",\"condition\":\"MINOR_DAMAGE\",\"note\":\"lecet\"}";
		sync(batch(inspection(clientId, "null", 16, "Rina", "DRAFT", a + "," + b)))
				.body("data.results[0].result", is("CREATED"));

		sync(batch(inspection(clientId, "null", 16, "Rina", "DRAFT", b + "," + a)))
				.body("data.results[0].result", is("DUPLICATE"));
	}

	@Test
	void s3MatchingBaseVersionWithDifferentPayloadIsUpdated() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 13, "Rina", "DRAFT", items(2))))
				.extract().path("data.results[0].inspection_id");

		sync(batch(inspection(clientId, "1", 13, "Budi", "DRAFT", items(5)))).statusCode(200)
				.body("data.results[0].result", is("UPDATED"))
				.body("data.results[0].server_version", is(2));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.inspector_name", is("Budi"))
				.body("data.version", is(2))
				.body("data.items", hasSize(5));
		audit(id).body("data", hasSize(2))
				.body("data[1].action", is("SYNC_UPDATED"))
				.body("data[1].from_status", is("DRAFT"));
	}

	@Test
	void s4StaleBaseVersionIsConflictAndServerDataStaysTheSame() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 12, "Rina", "DRAFT", items(2))))
				.extract().path("data.results[0].inspection_id");
		sync(batch(inspection(clientId, "1", 12, "Budi", "DRAFT", items(2))))
				.body("data.results[0].result", is("UPDATED"));

		sync(batch(inspection(clientId, "1", 12, "Cici", "DRAFT", items(4)))).statusCode(200)
				.body("data.results[0].result", is("CONFLICT"))
				.body("data.results[0].server_version", is(2))
				.body("data.results[0].server_status", is("DRAFT"));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.inspector_name", is("Budi"))
				.body("data.version", is(2))
				.body("data.items", hasSize(2));
		audit(id).body("data[2].action", is("SYNC_CONFLICT"));
	}

	@Test
	void s4ApprovedInspectionIsConflictEvenWithTheRightBaseVersion() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 11, "Rina", "SUBMITTED", items(14))))
				.extract().path("data.results[0].inspection_id");
		given().contentType("application/json").body("{\"to\":\"APPROVED\",\"actor\":\"supervisor\"}")
				.post("/api/v1/inspections/" + id + "/transition").then().statusCode(200);

		sync(batch(inspection(clientId, "2", 11, "Budi", "SUBMITTED", items(14)))).statusCode(200)
				.body("data.results[0].result", is("CONFLICT"))
				.body("data.results[0].server_status", is("APPROVED"))
				.body("data.results[0].server_version", is(2));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.inspector_name", is("Rina"))
				.body("data.status", is("APPROVED"));
	}

	@Test
	void inspectorNameWithControlCharacterIsRejected() {
		String clientId = UUID.randomUUID().toString();
		sync(batch(inspection(clientId, "null", 1, "Rina\\tX", "DRAFT", items(1))))
				.statusCode(200)
				.body("data.results[0].result", is("REJECTED"))
				.body("data.results[0].errors[0].field", is("inspector_name"))
				.body("data.results[0].errors[0].reason", is("must not contain control characters"));
	}

	@Test
	void s5OneInvalidItemIsRejectedAndTheOthersStillProcessed() {
		String good1 = UUID.randomUUID().toString();
		String bad = UUID.randomUUID().toString();
		String good2 = UUID.randomUUID().toString();
		String badItem = "{\"point_code\":\"SALAH\",\"condition\":\"GOOD\"}";

		sync(batch(
				inspection(good1, "null", 15, "Rina", "DRAFT", items(2)),
				inspection(bad, "null", 15, "Rina", "DRAFT", badItem),
				inspection(good2, "null", 15, "Rina", "DRAFT", items(1))))
				.statusCode(200)
				.body("data.results", hasSize(3))
				.body("data.results[0].client_id", is(good1))
				.body("data.results[0].result", is("CREATED"))
				.body("data.results[1].client_id", is(bad))
				.body("data.results[1].result", is("REJECTED"))
				.body("data.results[1].errors[0].field", is("items.SALAH"))
				.body("data.results[1].inspection_id", nullValue())
				.body("data.results[2].client_id", is(good2))
				.body("data.results[2].result", is("CREATED"));

		assertEquals(2, vehicleTotal(15));
	}

	@Test
	void submittedWithMissingPointsIsRejectedAndNothingIsSaved() {
		String clientId = UUID.randomUUID().toString();
		int before = vehicleTotal(14);

		sync(batch(inspection(clientId, "null", 14, "Rina", "SUBMITTED", items(2)))).statusCode(200)
				.body("data.results[0].result", is("REJECTED"))
				.body("data.results[0].errors", hasSize(12))
				.body("data.results[0].errors.field", hasItem("items.ENG_BAY"));

		assertEquals(before, vehicleTotal(14));
	}

	@Test
	void draftFromDeviceOnRecheckInspectionSavesEditsAndKeepsRecheck() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 12, "Rina", "SUBMITTED", items(14))))
				.extract().path("data.results[0].inspection_id");
		given().contentType("application/json").body("{\"to\":\"RECHECK\",\"actor\":\"supervisor\"}")
				.post("/api/v1/inspections/" + id + "/transition").then().statusCode(200);

		String edit = batch(inspection(clientId, "2", 12, "Budi", "DRAFT", items(14)));
		sync(edit).statusCode(200)
				.body("data.results[0].result", is("UPDATED"))
				.body("data.results[0].server_version", is(3));
		given().get("/api/v1/inspections/" + id).then()
				.body("data.inspector_name", is("Budi"))
				.body("data.status", is("RECHECK"))
				.body("data.version", is(3));

		// Kirim ulang perubahan yang sama: DUPLICATE, bukan CONFLICT.
		sync(edit).statusCode(200).body("data.results[0].result", is("DUPLICATE"));

		// Status di luar DRAFT/SUBMITTED tidak boleh dianggap DUPLICATE walau sama dengan status server.
		sync(batch(inspection(clientId, "3", 12, "Budi", "RECHECK", items(14)))).statusCode(200)
				.body("data.results[0].result", is("REJECTED"))
				.body("data.results[0].errors", hasSize(1))
				.body("data.results[0].errors[0].field", is("status"));

		sync(batch(inspection(clientId, "3", 12, "Budi", "SUBMITTED", items(14)))).statusCode(200)
				.body("data.results[0].result", is("UPDATED"));
		given().get("/api/v1/inspections/" + id).then()
				.body("data.status", is("SUBMITTED"))
				.body("data.version", is(4));
	}

	@Test
	void rejectedUpdateKeepsServerDataAndReportsServerVersion() {
		String clientId = UUID.randomUUID().toString();
		String id = sync(batch(inspection(clientId, "null", 13, "Rina", "DRAFT", items(2))))
				.extract().path("data.results[0].inspection_id");

		sync(batch(inspection(clientId, "1", 13, "Budi", "SUBMITTED", items(2)))).statusCode(200)
				.body("data.results[0].result", is("REJECTED"))
				.body("data.results[0].inspection_id", is(id))
				.body("data.results[0].server_version", is(1));

		given().get("/api/v1/inspections/" + id).then()
				.body("data.inspector_name", is("Rina"))
				.body("data.version", is(1))
				.body("data.status", is("DRAFT"));
	}

	@Test
	void bodyWithoutInspectionsArrayReturns400() {
		sync("{\"device_id\":\"tablet-07\"}").statusCode(400)
				.body("success", is(false))
				.body("errors[0].field", is("inspections"));
	}

	@Test
	void brokenClientIdIsRejectedWithoutStoppingTheBatch() {
		String good = UUID.randomUUID().toString();

		sync(batch(
				inspection("bukan-uuid", "null", 16, "Rina", "DRAFT", items(1)),
				inspection(good, "null", 16, "Rina", "DRAFT", items(1))))
				.statusCode(200)
				.body("data.results[0].result", is("REJECTED"))
				.body("data.results[0].errors[0].field", is("client_id"))
				.body("data.results[1].result", is("CREATED"));
	}

	@Test
	void sameNewClientIdSentInParallelCreatesOneRowAndOneAudit() throws Exception {
		String clientId = UUID.randomUUID().toString();
		String body = batch(inspection(clientId, "null", 14, "Rina", "DRAFT", items(3)));
		int threads = 6;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<String>> futures = new ArrayList<>();
		for (int i = 0; i < threads; i++) {
			futures.add(pool.submit(() -> {
				start.await();
				return sync(body).statusCode(200).extract().path("data.results[0].result");
			}));
		}
		start.countDown();

		int created = 0;
		int duplicate = 0;
		for (Future<String> future : futures) {
			String result = future.get(30, TimeUnit.SECONDS);
			if ("CREATED".equals(result)) {
				created++;
			} else if ("DUPLICATE".equals(result)) {
				duplicate++;
			}
		}
		pool.shutdown();

		assertEquals(1, created);
		assertEquals(threads - 1, duplicate);
		String id = given().get("/api/v1/inspections?vehicle_id=14&limit=1").then().extract().path("data[0].id");
		audit(id).body("data", hasSize(1)).body("data[0].inspection_id", notNullValue());
	}
}
