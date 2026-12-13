package com.firaz.inspection.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;

// Tiap tes memakai kendaraan sendiri (16 sampai 20), supaya jumlah datanya tidak bercampur dengan tes lain.
@QuarkusTest
class InspectionListTest {

	@Inject
	EntityManager em;

	private static final List<String> ALL_POINTS = List.of(
			"EXT_FRONT", "EXT_FRONT_RIGHT", "EXT_REAR_RIGHT", "EXT_REAR", "EXT_REAR_LEFT", "EXT_FRONT_LEFT",
			"EXT_ROOF", "INT_DRIVER_AREA", "INT_FRONT_PASSENGER", "INT_REAR_DRIVER_SIDE",
			"INT_REAR_PASSENGER_SIDE", "INT_TRUNK", "ENG_STARTUP", "ENG_BAY");

	private String create(int vehicleId, int pointCount) {
		StringBuilder items = new StringBuilder();
		for (int i = 0; i < pointCount; i++) {
			if (i > 0) {
				items.append(",");
			}
			items.append("{\"point_code\":\"").append(ALL_POINTS.get(i)).append("\",\"condition\":\"GOOD\"}");
		}
		String body = "{\"vehicle_id\":" + vehicleId + ",\"inspector_name\":\"Rina\",\"has_key\":true,\"items\":["
				+ items + "]}";
		return given().contentType("application/json").body(body)
				.post("/api/v1/inspections").then().statusCode(201).extract().path("data.id");
	}

	private ValidatableResponse list(String query) {
		return given().get("/api/v1/inspections" + query).then();
	}

	@Test
	void pagesThroughResultsNewestUpdateFirstAndReportsTotal() {
		String first = create(20, 0);
		String second = create(20, 0);
		String third = create(20, 0);

		list("?vehicle_id=20&limit=2&page=1").statusCode(200)
				.body("success", is(true))
				.body("meta.page", is(1))
				.body("meta.limit", is(2))
				.body("meta.total", is(3))
				.body("data", hasSize(2))
				.body("data[0].id", is(third))
				.body("data[1].id", is(second));
		list("?vehicle_id=20&limit=2&page=2").statusCode(200)
				.body("meta.page", is(2))
				.body("data", hasSize(1))
				.body("data[0].id", is(first));
		list("?vehicle_id=20&limit=2&page=3").statusCode(200)
				.body("meta.total", is(3))
				.body("data", hasSize(0));

		// Mengubah inspeksi paling lama membuatnya naik ke urutan pertama (updated_at menurun).
		given().contentType("application/json").body("{\"version\":1,\"inspector_name\":\"Budi\"}")
				.put("/api/v1/inspections/" + first).then().statusCode(200);
		list("?vehicle_id=20&limit=2&page=1").statusCode(200)
				.body("data[0].id", is(first))
				.body("data[0].inspector_name", is("Budi"));
	}

	@Test
	void filtersByStatus() {
		String complete = create(19, 14);
		create(19, 2);
		given().contentType("application/json").body("{\"to\":\"SUBMITTED\",\"actor\":\"rina\"}")
				.post("/api/v1/inspections/" + complete + "/transition").then().statusCode(200);

		list("?vehicle_id=19").statusCode(200).body("meta.total", is(2));
		list("?vehicle_id=19&status=SUBMITTED").statusCode(200)
				.body("meta.total", is(1))
				.body("data", hasSize(1))
				.body("data[0].id", is(complete))
				.body("data[0].status", is("SUBMITTED"))
				.body("data[0].version", is(2));
		list("?vehicle_id=19&status=DRAFT").statusCode(200).body("meta.total", is(1));
		list("?vehicle_id=19&status=APPROVED").statusCode(200)
				.body("meta.total", is(0))
				.body("data", hasSize(0));
	}

	@Test
	void usesDefaultsAndCapsLimitAtOneHundred() {
		list("").statusCode(200)
				.body("meta.page", is(1))
				.body("meta.limit", is(10))
				.body("data.size()", lessThanOrEqualTo(10));
		list("?limit=1000").statusCode(200)
				.body("meta.limit", is(100));
	}

	@Test
	void invalidParametersReturn400WithFieldErrors() {
		list("?page=0").statusCode(400)
				.body("success", is(false))
				.body("errors[0].field", is("page"));
		list("?limit=0").statusCode(400).body("errors[0].field", is("limit"));
		list("?limit=abc").statusCode(400).body("errors[0].field", is("limit"));
		list("?status=BUKAN_STATUS").statusCode(400).body("errors[0].field", is("status"));
		list("?vehicle_id=abc").statusCode(400).body("errors[0].field", is("vehicle_id"));
		list("?page=0&status=x").statusCode(400).body("errors", hasSize(2));
	}

	@Test
	void pageFarBeyondTheDataReturnsEmptyList() {
		list("?vehicle_id=18&page=2000000000&limit=100").statusCode(200)
				.body("meta.total", is(0))
				.body("data", hasSize(0));
	}

	@Transactional
	void setUpdatedAt(String id, Instant at) {
		em.createNativeQuery("update inspection set updated_at = :at where id = cast(:id as uuid)")
				.setParameter("at", at).setParameter("id", id).executeUpdate();
	}

	// Semua id lewat halaman offset (limit 2) sampai kosong. Kendaraan dipakai bersama tes lain, jadi jumlahnya tidak tetap.
	private List<String> walkOffset(String filter) {
		List<String> ids = new ArrayList<>();
		for (int page = 1; page < 200; page++) {
			List<String> rows = given().get("/api/v1/inspections?" + filter + "&limit=2&page=" + page)
					.then().statusCode(200).extract().path("data.id");
			if (rows.isEmpty()) {
				return ids;
			}
			ids.addAll(rows);
		}
		throw new AssertionError("halaman tidak pernah habis");
	}

	// Jalan lewat cursor sampai next_cursor habis; hasilnya daftar id berurutan.
	private List<String> walk(String filter, int limit) {
		List<String> ids = new ArrayList<>();
		String cursor = null;
		for (int guard = 0; guard < 50; guard++) {
			String q = "?" + filter + "&limit=" + limit + (cursor == null ? "" : "&cursor=" + cursor);
			var body = given().get("/api/v1/inspections" + q).then().statusCode(200).extract();
			ids.addAll(body.path("data.id"));
			cursor = body.path("meta.next_cursor");
			if (cursor == null) {
				return ids;
			}
		}
		throw new AssertionError("cursor tidak pernah habis");
	}

	@Test
	void cursorWalkMatchesOffsetPages() {
		for (int i = 0; i < 5; i++) {
			create(17, 0);
		}
		List<String> offset = walkOffset("vehicle_id=17");
		List<String> viaCursor = walk("vehicle_id=17", 2);
		assertEquals(offset, viaCursor);
		assertTrue(viaCursor.size() >= 5);

		String cursor = given().get("/api/v1/inspections?vehicle_id=17&limit=2").then().statusCode(200)
				.body("meta.page", is(1)).extract().path("meta.next_cursor");
		// Mode cursor: meta hanya limit dan next_cursor.
		list("?vehicle_id=17&limit=2&cursor=" + cursor).statusCode(200)
				.body("meta.limit", is(2))
				.body("meta.page", nullValue())
				.body("meta.total", nullValue())
				.body("data", hasSize(2));
	}

	@Test
	void rowsSharingUpdatedAtAcrossPageBoundaryAppearOnce() {
		List<String> ids = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			ids.add(create(16, 0));
		}
		Instant base = Instant.parse("2030-01-01T00:00:00.123456Z");
		setUpdatedAt(ids.get(0), base.plusSeconds(10));
		setUpdatedAt(ids.get(1), base);
		setUpdatedAt(ids.get(2), base);
		setUpdatedAt(ids.get(3), base.minusSeconds(10));
		setUpdatedAt(ids.get(4), base.minusSeconds(20));

		// limit 2: pasangan dengan waktu sama (indeks 1 dan 2) terbelah di batas halaman.
		List<String> viaCursor = walk("vehicle_id=16", 2);
		List<String> offset = walkOffset("vehicle_id=16");
		assertEquals(offset, viaCursor);
		assertTrue(viaCursor.size() >= 5);
		assertEquals(viaCursor.size(), new java.util.HashSet<>(viaCursor).size());
	}

	@Test
	void lastPageHasNoNextCursor() {
		create(16, 0);
		create(16, 0);
		// Jumlah baris kendaraan 15 bervariasi antar tes, tapi pasti di bawah 100 dan minimal 2.
		list("?vehicle_id=16&limit=100").statusCode(200)
				.body("meta.next_cursor", nullValue());
		list("?vehicle_id=16&limit=1").statusCode(200)
				.body("meta.next_cursor", org.hamcrest.Matchers.notNullValue());
	}

	@Test
	void cursorTogetherWithPageIs400() {
		create(16, 0);
		create(16, 0);
		String cursor = given().get("/api/v1/inspections?vehicle_id=16&limit=1").then().statusCode(200)
				.extract().path("meta.next_cursor");
		list("?vehicle_id=16&cursor=" + cursor + "&page=1").statusCode(400)
				.body("errors[0].field", is("cursor"))
				.body("errors[0].reason", is("use either page or cursor"));
	}

	@Test
	void garbageCursorIs400() {
		list("?cursor=!!!").statusCode(400)
				.body("errors[0].field", is("cursor"))
				.body("errors[0].reason", is("invalid cursor"));
		// base64url valid tapi isinya bukan <waktu>|<uuid>
		list("?cursor=aGVsbG8").statusCode(400)
				.body("errors[0].reason", is("invalid cursor"));
	}

	@Test
	void offsetResponseKeepsPageLimitTotal() {
		create(16, 0);
		list("?vehicle_id=16").statusCode(200)
				.body("meta.page", is(1))
				.body("meta.limit", is(10))
				.body("meta.total", is(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
	}

	@Test
	void otherEndpointsStillHaveNoMetaField() {
		given().get("/api/v1/vehicles").then().statusCode(200).body("meta", nullValue());
	}
}
