# SUBMISSION

| Item | Isi |
|---|---|
| Nama kandidat | <!-- FIRAZ --> |
| URL repository | https://github.com/firawz/vehicle-inspection-service-java |
| Tag final | `v1.0-submission` |
| Tanggal selesai | <!-- FIRAZ --> |
| Total jam kerja (perkiraan jujur) | <!-- FIRAZ --> |

## 1. Cara verifikasi

| Langkah | Perintah / URL |
|---|---|
| Backend + database | `docker compose up --build` (http://localhost:8080) |
| OpenAPI | `http://localhost:8080/q/openapi` |
| Health | `http://localhost:8080/q/health` |
| Tes backend | `cd backend && ./mvnw test` (Docker must be running) |
| Seed data 50.000 inspeksi | `python3 scripts/seed_via_api.py --count 50000` |
| Frontend | `cd frontend && npm install && npm run dev` (Node.js 22.22+, opens on http://localhost:5173) |
| Tes frontend | `cd frontend && npm test` |

## 2. Status fitur

| Item | Status | Catatan |
|---|---|---|
| E1 GET /api/v1/vehicles (20 kendaraan dari migrasi) | Selesai | |
| E2 POST /api/v1/inspections | Selesai | |
| E3 PUT /api/v1/inspections/{id} | Selesai | |
| E4 GET /api/v1/inspections/{id} | Selesai | |
| E5 GET /api/v1/inspections | Selesai | Plus optional `cursor` (bonus B3) |
| E6 POST /api/v1/inspections/{id}/transition | Selesai | |
| E7 POST /api/v1/inspections/sync | Selesai | |
| E8 GET /api/v1/inspections/{id}/audit | Selesai | |
| R1 point_code, condition, dan vehicle_id valid | Selesai | |
| R2 tanpa kunci, titik ENGINE wajib NOT_INSPECTABLE | Selesai | Also mirrored in the form |
| R3 NOT_INSPECTABLE wajib note, MAJOR_DAMAGE wajib foto | Selesai | Also mirrored in the form |
| R4 transisi status sah (selain itu 409) | Selesai | |
| R5 SUBMITTED hanya bila 14 titik terisi | Selesai | Server only; the form shows each missing point |
| R6 hanya DRAFT/RECHECK yang bisa diubah, version basi ditolak (409) | Selesai | |
| R7 audit log tercatat di MongoDB | Selesai | |
| S1 sync: client_id baru, CREATED | Selesai | |
| S2 sync: kirim ulang batch sama, DUPLICATE | Selesai | |
| S3 sync: base_version sesuai, UPDATED | Selesai | |
| S4 sync: data basi atau APPROVED, CONFLICT | Selesai | |
| S5 sync: satu item invalid, item lain tetap diproses | Selesai | |
| Health check memeriksa PostgreSQL dan MongoDB | Selesai | |
| Migrasi database dan index | Selesai | Flyway V1 to V6 |
| Tes otomatis (minimal 4) | Selesai | Backend 80 tests (`./mvnw test`), frontend 41 tests (`npm test`) |
| Frontend: halaman form inspeksi | Selesai | See README § Frontend |
| Bonus (maksimal 1, sebutkan yang dikerjakan) | Selesai | B3 keyset pagination, numbers in `docs/perf/keyset.txt` |

## 3. Performa (sebelum dan sesudah)

50,001 inspections (45,069 SUBMITTED). Index commit: `b9c7b97` (`perf: add index for the inspection list query`,
index `(status, updated_at DESC, id)`). SQL times from `EXPLAIN (ANALYZE)`, HTTP times are medians.

| Query / endpoint | Sebelum (ms) | Sesudah (ms) | Perubahan | Ringkasan EXPLAIN |
|---|---|---|---|---|
| `GET /inspections?status=SUBMITTED&limit=20&page=1` | SQL 7.92, HTTP 17 | SQL 0.046, HTTP 9 | SQL about 170x faster | Seq Scan + top-N sort replaced by an index scan of 20 rows |
| `GET /inspections?status=SUBMITTED&limit=20&page=2000` | SQL 17.38, HTTP 21 | SQL 5.86, HTTP 11 | SQL about 3x faster | Sort spilling to disk replaced by an index scan; OFFSET still reads 40,000 index entries |

`count(*)` for `meta.total` stays about 5.8 ms (Seq Scan, 90% of rows match). Keyset pagination (B3) removes both
costs for deep pages: page 2000 through `cursor` is 3.8 ms HTTP median against 15.1 ms by offset in the same run, and
0.039 ms / 3 buffers in SQL (`docs/perf/keyset.txt`).

## 4. Refleksi (maksimal 3 kalimat per jawaban)

**Q1.** Bagian mana dari implementasi Anda yang paling berisiko, dan mengapa?

<!-- FIRAZ -->

**Q2.** Jika Anda punya satu hari tambahan, apa yang Anda perbaiki lebih dulu?

<!-- FIRAZ -->

## 5. Asumsi dan keputusan di luar kontrak

- `checklist.json` lives in `backend/src/main/resources/`; the frontend imports the same file.
- Browser access to the API is limited to the origins in `CORS_ORIGINS` (default `http://localhost:5173`).
- E5 adds `meta.next_cursor` and an optional `cursor` parameter (B3); the `page`/`limit`/`total` contract is unchanged.
- Form behaviour (actor, name length, submit saves first, server messages shown as sent): README § Assumptions.

## 6. Belum dikerjakan atau diketahui bermasalah (beserta alasan)

- The form has no offline mode and does not use the sync endpoint (E7): the test asks for one online form screen.
- No audit log panel (E8) and no supervisor actions (approve, recheck) in the form: not part of the requested screen;
  they work through the API.
- No inspection list page (bonus B2): only one bonus is allowed and B3 was chosen.
- Frontend tests cover the pure modules (form model, client rules, error mapping, API client); the screen itself was
  checked by hand in a browser at 1280 px and 768 px against the running backend, not by automated UI tests.

## 7. Deklarasi AI (ringkas; detail lengkap di README.md)

<!-- FIRAZ -->
