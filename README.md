# Vehicle Inspection Service

Technical test (Fullstack, Java Quarkus + React). Inspectors fill a 14-point checklist per vehicle, devices can work
offline and sync later, a supervisor approves or asks for a recheck. Backend: Quarkus 3.40 on Java 21, PostgreSQL for
inspections, MongoDB for the audit log. Frontend: one React + TypeScript screen, the inspection form.

## Architecture

```
frontend/ (Vite, React, TypeScript)  ──HTTP──▶  backend/ (Quarkus REST, port 8080)
                                                  resource → service → repository
                                                  ├─ PostgreSQL: vehicle, inspection, inspection_item (Flyway migrations)
                                                  └─ MongoDB: audit log, one document per event (append-only)
```

- **Backend** (`backend/src/main/java/com/firaz/inspection/`): `resource` validates input and maps HTTP, `service` holds
  the business rules R1 to R7 and the sync logic, `repository` holds the queries. Errors go through central exception
  mappers into one envelope (`{success, message, errors[{field, reason}]}`). Each request is logged as JSON with a
  request id (`X-Request-Id`, generated when missing).
- **Checklist**: `backend/src/main/resources/checklist.json` (moved there from the repository root). The backend loads it
  at startup; the frontend imports the same file at build time, so there is one copy.
- **Frontend** (`frontend/src/`): `api/` is the typed client and the data hooks (TanStack Query), `form/` is the form
  model and the client-side rules (pure functions with tests), `pages/` and `components/` are the screen.

## Running

Requirements: Docker, Java 21 (for running tests), Node.js 22.22 or newer (required by React Router 8; tested on Node 26), Python 3.8+ (seed script).

| What | Command |
|---|---|
| Backend + PostgreSQL + MongoDB | `docker compose up --build` (API on http://localhost:8080; works without a `.env` file) |
| OpenAPI | http://localhost:8080/q/openapi |
| Health (readiness checks PostgreSQL and MongoDB) | http://localhost:8080/q/health |
| Backend tests | `cd backend && ./mvnw test` (Docker must be running: tests start throw-away databases) |
| Frontend | `cd frontend && npm install && npm run dev`, then open http://localhost:5173 |
| Frontend tests and checks | `cd frontend && npm test && npm run lint && npm run build` |
| Seed 50,000 inspections | `python3 scripts/seed_via_api.py --count 50000` |
| List latency | `python3 scripts/measure_list.py "status=SUBMITTED&limit=20&page=1"` |

Configuration:
- Root `.env.example`: database names and passwords, and `CORS_ORIGINS` (origins allowed to call the API from a
  browser, comma-separated, default `http://localhost:5173`). Database ports are not published by default; copy
  `docker-compose.override.example.yml` to `docker-compose.override.yml` to reach them from the host.
- `frontend/.env.example`: `VITE_API_URL` (backend address, default `http://localhost:8080` when unset).

## Frontend

One screen, at `/inspections/new` and `/inspections/:id`.

| State | 1280 px | 768 px |
|---|---|---|
| New form | ![New form at 1280 px](docs/screenshots/new-1280.png) | ![New form at 768 px](docs/screenshots/new-768.png) |
| Client-side errors (R3) | ![Errors at 1280 px](docs/screenshots/errors-1280.png) | ![Errors at 768 px](docs/screenshots/errors-768.png) |
| SUBMITTED, read-only | ![Read-only at 1280 px](docs/screenshots/readonly-1280.png) | ![Read-only at 768 px](docs/screenshots/readonly-768.png) |
| Stale version (409) | ![Stale banner at 1280 px](docs/screenshots/stale-1280.png) | ![Stale banner at 768 px](docs/screenshots/stale-768.png) |

- **Simpan Draft** creates the inspection (E2) or updates it with its current `version` (E3). **Submit** saves first when
  there are unsaved changes, then moves the inspection to SUBMITTED (E6). Status and version are always shown.
- Client-side checks mirror R2 and R3: switching the key off locks both ENGINE points to NOT_INSPECTABLE (with a default
  note) and switching it back restores what was there; NOT_INSPECTABLE needs a note; MAJOR_DAMAGE needs a photo name.
  The server stays the authority (for example R5, all 14 points, is only checked by the server).
- Server errors appear under their field (`items.<POINT_CODE>`, `inspector_name`, ...); errors without a field on the
  screen go to a summary at the top. Every save and submit ends with a toast.
- A stale version (409) shows a banner with "Muat versi terbaru"; local edits stay until that button is pressed.
  SUBMITTED and APPROVED inspections are read-only; RECHECK can be edited and submitted again.

## Bonus: keyset pagination (B3)

`GET /api/v1/inspections` accepts an optional `cursor` (the `meta.next_cursor` of the previous page). Without `cursor` the
endpoint works exactly as the contract says (`page`, `limit`, `meta.page/limit/total`). With `cursor` it skips the
`count(*)` and reads only the rows after the cursor, so a deep page costs the same as the first one. Numbers with 50,001
inspections are in `docs/perf/keyset.txt` (page 2000: offset 15.1 ms, cursor 3.8 ms HTTP median).

## Technical decisions and trade-offs

<!-- FIRAZ: write at least three decisions with their trade-offs, in your own words:
     (1) why MongoDB for the audit log instead of PostgreSQL,
     (2) the idempotency and conflict strategy of the sync endpoint (E7),
     (3) one performance decision (index in b9c7b97 and/or keyset pagination). -->

## Assumptions

- The checklist is the only one in use (`CAR`, 14 points); there is no endpoint to change it.
- `actor` of a status change made from the form is the inspector name on the form.
- `inspector_name` length is counted like Java `String.length()` (UTF-16 units), at most 100, after trimming spaces.
- The form shows server error reasons as the API sends them (English); labels and client-side messages are Indonesian.
- Submit from the form saves unsaved changes first, because E6 changes only the status.
- The form has no supervisor actions (approve, recheck); those are done through the API (E6).
- The form works online only. Offline work is what the sync endpoint (E7) is for; the screen does not use it.
- E5 keeps `id` ascending as the second sort key after `updated_at` descending, so pages are stable when two rows share
  a timestamp. `meta.next_cursor` is an extra field; it is omitted on the last page.

## Deklarasi penggunaan AI
Soal ini membolehkan penggunaan AI. Saya memakai asisten coding AI (Claude, lewat sesi chat di editor/terminal) sepanjang pengerjaan.

### Bagian yang dibantu AI
- Kode backend di `backend/src/main`: entity, DTO, service, resource, validator R4 & R7, error mapping, dan offline sync (E7). Dikerjakan bertahap untuk di analisa, di mengerti karena belum terbiasa dengan process java, satu endpoint per commit.
- Seluruh test di `backend/src/test`, kecuali `GreetingResourceTest` dan `GreetingResourceIT` yang dibuat generator code.quarkus.io saat project dibuat.
- Index `V4__add_inspection_list_index.sql`, `v5`, `v6` untuk performance enhancement.
- Draf pesan commit. Saya yang menyalin dan menekan commit.
- Code frontend full AI
- Membuat OpenApi

### Bagian yang saya kerjakan sendiri
- Kode backend di `backend/src/main`: Service Inspection (CRUD), Controller -> service -> repository -> entity vehicle
- Memutuskan urutan kerja dan pilihan, misalnya apakah bonus B2 atau B3 dikerjakan, dan meminta `.env.example` diperiksa.
- Keputusan desain yang mengubah kode: id inspeksi memakai UUID (migrasi diubah), DTO tetap memakai `record`, perubahan yang tidak perlu di commit dibatalkan kecuali `Envelope`, dan pilihan aturan validasi `@NotNull` / `@NotBlank` untuk request POST.
- Membuat `Dockerfile` dan `docker-compose.yml`.
- Menjalankan pengukuran di terminal saya sendiri (50.001 inspeksi, `EXPLAIN ANALYZE` sebelum dan sesudah index) dan memeriksa hasilnya.
- Membuat semua commit & push.

### Cara saya memeriksa hasil AI
- Menjalankan test (`./mvnw test`) dan membaca hasilnya.
- Mengukur performa query sendiri, bukan hanya percaya klaim AI.
- Menguji clone bersih dengan `docker compose up --build`.
- Mencoba API yang dibuat ai via Postman
- Code review dan analisa behaviour java, panache, quarkus. 

### Satu contoh AI salah
AI memberi perintah ukur index yang salah (`trap EXIT` tidak jalan di terminal interaktif), jadi hasil "sesudah" sama dengan "sebelum". Dari hasil yang sama persis itu ketahuan ada yang salah. Perintah diperbaiki dan pengukuran saya ulang.