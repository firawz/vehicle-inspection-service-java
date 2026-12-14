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
  model and the client-side rules (pure functions with tests), `pages/` and `components/` are the screen, styled with
  Tailwind CSS v4 utility classes.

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
| Client-side errors (R3, empty points) | ![Errors at 1280 px](docs/screenshots/errors-1280.png) | ![Errors at 768 px](docs/screenshots/errors-768.png) |
| SUBMITTED, read-only | ![Read-only at 1280 px](docs/screenshots/readonly-1280.png) | ![Read-only at 768 px](docs/screenshots/readonly-768.png) |
| Stale version (409) | ![Stale banner at 1280 px](docs/screenshots/stale-1280.png) | ![Stale banner at 768 px](docs/screenshots/stale-768.png) |

- **Simpan Draft** creates the inspection (E2) or updates it with its current `version` (E3). **Submit** saves first when
  there are unsaved changes, then moves the inspection to SUBMITTED (E6). Status and version are always shown.
- Client-side checks mirror R2 and R3: switching the key off locks both ENGINE points to NOT_INSPECTABLE (with a default
  note) and switching it back restores what was there; NOT_INSPECTABLE needs a note; MAJOR_DAMAGE needs a photo name.
  Submit also needs a condition on every point and the screen shows how many are still empty; Simpan Draft accepts a
  partly filled form. The server stays the authority (R5 is still checked by the server).
- A point shows only its four conditions until it needs more: the note and photo fields open for MINOR_DAMAGE,
  MAJOR_DAMAGE and NOT_INSPECTABLE, when they already hold text or the point has an error, or through "Tambah catatan
  atau foto". "Tandai semua Baik" sets GOOD on the empty points of one section and never overwrites a chosen condition.
- Server errors appear under their field (`items.<POINT_CODE>`, `inspector_name`, ...); errors without a field on the
  screen go to a summary at the top. Every server result (saved, submitted, failed, conflict) ends with a toast; a
  failed client-side check moves focus to the first error instead.
- A stale version (409) shows a banner with "Muat versi terbaru"; local edits stay until that button is pressed.
  SUBMITTED and APPROVED inspections are read-only, with a message that says why; RECHECK can be edited and submitted
  again and shows a notice that the supervisor asked for a recheck.
- Styling is Tailwind CSS v4 with the default palette: zinc for neutrals, colour only for meaning (condition, status,
  errors). Below 1024 px the status, progress and actions sit in a bar fixed to the bottom of the screen.

## Bonus: keyset pagination (B3)

`GET /api/v1/inspections` accepts an optional `cursor` (the `meta.next_cursor` of the previous page). Without `cursor` the
endpoint works exactly as the contract says (`page`, `limit`, `meta.page/limit/total`). With `cursor` it skips the
`count(*)` and reads only the rows after the cursor, so a deep page costs the same as the first one. Numbers with 50,001
inspections are in `docs/perf/keyset.txt` (page 2000: offset 15.1 ms, cursor 3.8 ms HTTP median).

## Technical decisions and trade-offs

### 1. MongoDB untuk audit log, bukan PostgreSQL

Karena sifat datanya yang dinamis dan volumenya bisa terus bertambah. Payload dari setiap aktivitas audit biasanya
memiliki struktur yang berbeda-beda dan sering berubah mengikuti perkembangan fitur. Dengan skema MongoDB yang
fleksibel, variasi payload tersebut bisa langsung disimpan tanpa perlu repot melakukan migrasi skema setiap ada
perubahan. Di service ini pun isi `meta` sudah berbeda per jenis event: `STATUS_CHANGE` menyimpan `note`, sedangkan
event sync menyimpan `client_id`, `device_id`, `base_version`, `server_version`, dan daftar error.

**Trade-off:** PostgreSQL dan MongoDB tidak bisa berada dalam satu transaksi. Audit ditulis paling akhir, masih di dalam
transaksi PostgreSQL. Kalau penulisan ke MongoDB gagal, perubahan di PostgreSQL ikut dibatalkan, jadi tidak ada
perubahan status tanpa catatan audit (R7). Sebaliknya, kalau MongoDB berhasil lalu commit PostgreSQL gagal, tersisa
satu catatan audit tanpa perubahan data. Celah ini diterima karena jauh lebih jarang dan lebih aman daripada kehilangan
audit.

### 2. Idempotensi dan konflik pada sync (E7)

Untuk mencegah duplikasi data saat client melakukan retry, setiap inspeksi membawa `client_id`, yaitu UUID yang dibuat
di sisi client. Key ini melekat pada inspeksinya: dibuat sekali saat inspeksi pertama kali dibuat di perangkat, lalu
dipakai di setiap sync berikutnya untuk inspeksi yang sama. Kolom `client_id` di PostgreSQL unik, jadi satu `client_id`
selalu menunjuk ke satu inspeksi di server.

Hasil untuk satu inspeksi ditentukan dengan urutan berikut:

- `client_id` belum ada di server: inspeksi dibuat (`CREATED`).
- Isinya sama persis dengan data server (kendaraan, nama, kunci, status, dan semua item; urutan item tidak penting):
  `DUPLICATE`. Tidak ada yang ditulis dan tidak ada audit, jadi retry dengan isi yang sama aman diulang berapa kali pun.
- Isinya berbeda: dianggap perubahan. Konflik dicegah dengan optimistic locking lewat `base_version`, yaitu versi
  server terakhir yang dilihat perangkat. Kalau `base_version` sudah basi, atau inspeksi di server sudah SUBMITTED
  atau APPROVED, hasilnya `CONFLICT` beserta `server_version` dan `server_status`. Data server tidak ditimpa dan
  perangkat yang harus menarik versi terbaru.
- Selain itu perubahan divalidasi (R1–R5). Kalau lolos hasilnya `UPDATED` dan versinya naik, kalau tidak `REJECTED`
  dengan daftar error.

Dua request dengan `client_id` yang sama tidak diproses bersamaan: setiap inspeksi mengambil
`pg_advisory_xact_lock` berdasarkan `client_id`, jadi request kedua menunggu yang pertama commit lalu menjadi
`DUPLICATE` atau `CONFLICT`. Setiap inspeksi dalam batch diproses di transaksinya sendiri, jadi satu inspeksi yang
gagal tidak menggagalkan yang lain.

**Trade-off:** tidak ada penggabungan otomatis (merge). Kalau dua perangkat mengubah inspeksi yang sama, perangkat yang
datang belakangan selalu mendapat `CONFLICT` dan perubahannya harus diulang dari versi server. Pilihan ini lebih
sederhana dan tidak pernah diam-diam menimpa data, tetapi memindahkan beban penyelesaian konflik ke perangkat.

### 3. Keputusan performa: indeks untuk daftar inspeksi (E5)

Daftar inspeksi difilter berdasarkan status dan diurutkan `updated_at DESC, id`. Tanpa indeks, PostgreSQL membaca
seluruh tabel (Seq Scan) lalu mengurutkan semuanya hanya untuk mengambil 20 baris. Di commit `b9c7b97` ditambahkan
indeks `(status, updated_at DESC, id)` yang urutannya sama persis dengan filter dan sort E5 (migrasi V4). Diukur dengan
50.001 inspeksi:

| Query | Sebelum | Sesudah |
|---|---|---|
| SQL halaman 1 | 7,92 ms | 0,046 ms |
| SQL halaman 2000 | 17,38 ms | 5,86 ms |
| HTTP median halaman 1 | 17 ms | 9 ms |
| HTTP median halaman 2000 | 21 ms | 11 ms |

Untuk E5 tanpa filter status, commit `86f9264` menambahkan indeks `(vehicle_id, updated_at DESC, id)` dan
`(updated_at DESC, id)` (migrasi V6).

**Trade-off:** setiap indeks menambah biaya pada insert dan update, karena indeksnya ikut diperbarui. Ini diterima
karena inspeksi jauh lebih sering dibaca daripada ditulis. Halaman dalam dengan `OFFSET` tetap membaca semua baris
sebelumnya (halaman 2000 = 40.000 entri indeks), sehingga ditambahkan juga keyset pagination lewat `cursor` (bonus
B3): halaman 2000 turun dari 15,1 ms ke 3,8 ms (`docs/perf/keyset.txt`). `count(*)` untuk `meta.total` tidak berubah
(sekitar 5,8 ms) dan dilewati di mode cursor.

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