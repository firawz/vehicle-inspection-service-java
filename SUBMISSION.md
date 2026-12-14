# SUBMISSION

| Item | Isi |
|---|---|
| Nama kandidat | Ahmad FIRAZ  |
| URL repository | https://github.com/firawz/vehicle-inspection-service-java |
| Tag final | `v1.0-submission` |
| Tanggal selesai | 14 December 2026|
| Total jam kerja (perkiraan jujur) | Mulai Jam 12 hari Minggu, Selesai jam 9 Pagi hari Senin |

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
| E1 GET /api/v1/vehicles (20 kendaraan dari migrasi) | Selesai | `VehicleResourceTest` |
| E2 POST /api/v1/inspections | Selesai | `InspectionCreateTest` |
| E3 PUT /api/v1/inspections/{id} | Selesai | `InspectionGetUpdateTest` |
| E4 GET /api/v1/inspections/{id} | Selesai | `InspectionGetUpdateTest` |
| E5 GET /api/v1/inspections | Selesai | `InspectionListTest`; ditambah parameter opsional `cursor` (bonus B3), kontrak `page`/`limit`/`total` tidak berubah |
| E6 POST /api/v1/inspections/{id}/transition | Selesai | `InspectionTransitionTest`; baris dikunci saat transisi agar dua transisi paralel tidak sama-sama berhasil |
| E7 POST /api/v1/inspections/sync | Selesai | `InspectionSyncTest` |
| E8 GET /api/v1/inspections/{id}/audit | Selesai | `InspectionAuditTest`, `AuditServiceTest` |
| R1 point_code, condition, dan vehicle_id valid | Selesai | `InspectionCreateTest`, `ChecklistServiceTest`; daftar titik dibaca dari `checklist.json` |
| R2 tanpa kunci, titik ENGINE wajib NOT_INSPECTABLE | Selesai | Dicek di server; di form, mematikan kunci otomatis mengisi titik ENGINE |
| R3 NOT_INSPECTABLE wajib note, MAJOR_DAMAGE wajib foto | Selesai | Dicek di server dan di form sebelum request dikirim |
| R4 transisi status sah (selain itu 409) | Selesai | `InspectionTransitionTest`, `InspectionStatusTest` |
| R5 SUBMITTED hanya bila 14 titik terisi | Selesai | Dicek di server, satu error per titik yang kurang; form juga mengecek sebelum Submit dan menampilkan jumlah titik yang belum diisi |
| R6 hanya DRAFT/RECHECK yang bisa diubah, version basi ditolak (409) | Selesai | `InspectionGetUpdateTest`; form menampilkan banner "Data sudah berubah di tempat lain" |
| R7 audit log tercatat di MongoDB | Selesai | Ditulis di dalam transaksi PostgreSQL: kalau MongoDB gagal, perubahan dibatalkan |
| S1 sync: client_id baru, CREATED | Selesai | `InspectionSyncTest.s1…` |
| S2 sync: kirim ulang batch sama, DUPLICATE | Selesai | `InspectionSyncTest.s2…`; urutan item tidak berpengaruh, tanpa baris dan audit baru |
| S3 sync: base_version sesuai, UPDATED | Selesai | `InspectionSyncTest.s3…` |
| S4 sync: data basi atau APPROVED, CONFLICT | Selesai | `InspectionSyncTest.s4…`; data server tidak berubah |
| S5 sync: satu item invalid, item lain tetap diproses | Selesai | `InspectionSyncTest.s5…`; tiap inspeksi diproses di transaksinya sendiri |
| Health check memeriksa PostgreSQL dan MongoDB | Selesai | `HealthAndOpenApiTest`; `/q/health/ready` |
| Migrasi database dan index | Selesai | Flyway V1 sampai V6; index daftar inspeksi di V4 dan V6 |
| Tes otomatis (minimal 4) | Selesai | Backend 80 tes (`./mvnw test`), frontend 48 tes (`npm test`) |
| Frontend: halaman form inspeksi | Selesai | Tailwind CSS v4; dicek manual di browser pada lebar 1280 dan 768 px; screenshot di README § Frontend |
| Bonus (maksimal 1, sebutkan yang dikerjakan) | Selesai | B3 keyset pagination; angka di `docs/perf/keyset.txt` |

## 3. Performa (sebelum dan sesudah)

Data: 50.001 inspeksi (45.069 SUBMITTED). Commit index: `b9c7b97` (`perf: add index for the inspection list query`),
index `(status, updated_at DESC, id)` yang urutannya sama dengan filter dan sort E5. Waktu SQL dari
`EXPLAIN (ANALYZE)`, waktu HTTP berupa median.

| Query / endpoint | Sebelum (ms) | Sesudah (ms) | Perubahan | Ringkasan EXPLAIN |
|---|---|---|---|---|
| `GET /inspections?status=SUBMITTED&limit=20&page=1` | SQL 7,92; HTTP 17 | SQL 0,046; HTTP 9 | SQL ±170x lebih cepat, HTTP ±1,9x | Seq Scan + top-N sort diganti index scan yang hanya membaca 20 baris |
| `GET /inspections?status=SUBMITTED&limit=20&page=2000` | SQL 17,38; HTTP 21 | SQL 5,86; HTTP 11 | SQL ±3x lebih cepat, HTTP ±1,9x | Sort yang tumpah ke disk diganti index scan; OFFSET tetap membaca 40.000 entri index |

`count(*)` untuk `meta.total` tetap ±5,8 ms (Seq Scan, karena 90% baris cocok dengan filter). Untuk halaman dalam,
keyset pagination (B3) menghilangkan kedua biaya itu. Halaman 2000 lewat `cursor` 3,8 ms (median HTTP), dibanding
15,1 ms lewat offset di run yang sama; di SQL hanya 0,039 ms dan 3 buffer (`docs/perf/keyset.txt`). Isi 20 barisnya
sama persis dengan halaman offset.

## 4. Refleksi (maksimal 3 kalimat per jawaban)

**Q1.** Bagian mana dari implementasi Anda yang paling berisiko, dan mengapa?

Bagian paling berisiko adalah penulisan audit log ke MongoDB, karena PostgreSQL dan MongoDB tidak bisa berada dalam
satu transaksi. Audit memang ditulis di dalam transaksi PostgreSQL sehingga kalau MongoDB gagal, perubahan data ikut
dibatalkan, tetapi kalau MongoDB berhasil lalu commit PostgreSQL gagal, tersisa catatan audit tanpa perubahan data.
Kasusnya jarang, tetapi audit log bisa tidak sepenuhnya cocok dengan data sebenarnya.

**Q2.** Jika Anda punya satu hari tambahan, apa yang Anda perbaiki lebih dulu?

Saya akan menambah tes end-to-end untuk form (misalnya dengan Playwright) yang menjalankan alur simpan, submit, dan
konflik versi terhadap backend asli. Sekarang tes frontend hanya mencakup logika form dan pemanggilan API, sedangkan
tampilannya baru dicek manual di browser.

## 5. Asumsi dan keputusan di luar kontrak

Daftar lengkap di README § Assumptions; ringkasnya:

- Checklist yang dipakai hanya satu (`CAR`, 14 titik), disimpan di `backend/src/main/resources/checklist.json`.
  Frontend memakai file yang sama, jadi tidak ada salinan kedua. Tidak ada endpoint untuk mengubahnya.
- Akses API dari browser dibatasi ke origin di `CORS_ORIGINS` (default `http://localhost:5173`, dev server Vite).
- E5 diurutkan `updated_at` DESC lalu `id` ASC, supaya halaman tetap stabil kalau dua baris punya waktu yang sama.
- E5 ditambah parameter opsional `cursor` dan field `meta.next_cursor` (bonus B3). Field ini tidak muncul di halaman
  terakhir. Kontrak `page`/`limit`/`total` tidak berubah. `cursor` dan `page` tidak boleh dikirim bersamaan (400).
- `actor` untuk perubahan status dari form adalah nama inspektur di form.
- Panjang `inspector_name` dihitung seperti `String.length()` di Java (unit UTF-16), maksimal 100, setelah spasi di
  awal dan akhir dibuang.
- Submit dari form menyimpan perubahan yang belum tersimpan lebih dulu, karena E6 hanya mengubah status.
- Pesan error dari server ditampilkan apa adanya (bahasa Inggris); label dan pesan validasi di form berbahasa Indonesia.
- Sync (E7): untuk inspeksi berstatus RECHECK, DRAFT dari perangkat berarti "simpan perubahan tanpa submit", jadi status
  di server tetap RECHECK (RECHECK ke DRAFT bukan transisi sah di R4).

## 6. Belum dikerjakan atau diketahui bermasalah (beserta alasan)

Belum dikerjakan:

- Form tidak punya mode offline dan tidak memakai endpoint sync (E7). Soal meminta satu layar form online; E7 tersedia
  dan teruji lewat API.
- Form tidak punya panel audit log (E8) dan tombol supervisor (approve, recheck). Keduanya di luar layar yang diminta
  dan bisa dipakai lewat API.
- Tidak ada halaman daftar inspeksi (bonus B2), karena bonus maksimal satu dan yang dipilih B3.
- Belum ada tes end-to-end untuk tampilan form. Tes frontend mencakup logika form, aturan validasi di client, pemetaan
  error, dan pemanggilan API; layarnya dicek manual di browser pada lebar 1280 dan 768 px terhadap backend asli.

Diketahui bermasalah atau terbatas:

- Audit log ditulis ke dua database tanpa transaksi bersama. Kalau penulisan ke MongoDB berhasil lalu commit
  PostgreSQL gagal, tersisa catatan audit tanpa perubahan data (lihat Q1 dan README § Technical decisions nomor 1).
- `count(*)` untuk `meta.total` di mode offset tetap Seq Scan (±5,8 ms pada 50.001 data), karena sekitar 90% baris
  cocok dengan filter. Mode `cursor` melewati count ini.
- Konflik sync tidak digabung otomatis: perangkat yang datang belakangan mendapat `CONFLICT` dan harus mengulang
  perubahannya dari versi server.
- Frontend mensyaratkan Node.js 22.22 atau lebih baru (kebutuhan React Router 8), tetapi baru diuji di Node.js 26.
- Audit aksesibilitas form (Web Interface Guidelines) tidak menemukan masalah label, keyboard, atau kontras, dan dua
  temuan fokus sudah diperbaiki. Temuan kecil lain belum dikerjakan, misalnya `translate="no"` pada kode titik dan
  atribut `name` di input.

## 7. Deklarasi AI (ringkas; detail lengkap di README.md)

<!-- FIRAZ -->
