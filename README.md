# vehicle-inspection-service-java

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/vehicle-inspection-service-java-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- REST ([guide](https://quarkus.io/guides/rest)): Build RESTful web services and APIs using Jakarta REST (formerly JAX-RS)

## Provided Code

### REST

Easily start your REST Web Services

[Related guide section...](https://quarkus.io/guides/getting-started-reactive#reactive-jax-rs-resources)

## Deklarasi penggunaan AI
Soal ini membolehkan penggunaan AI. Saya memakai asisten coding AI (Claude, lewat sesi chat di editor/terminal) sepanjang pengerjaan.

### Bagian yang dibantu AI
- Kode backend di `backend/src/main`: entity, DTO, service, resource, validator R4 & R7, error mapping, dan offline sync (E7). Dikerjakan bertahap untuk di analisa, di mengerti karena belum terbiasa dengan process java, satu endpoint per commit.
- Seluruh test di `backend/src/test`, kecuali `GreetingResourceTest` dan `GreetingResourceIT` yang dibuat generator code.quarkus.io saat project dibuat.
- `Dockerfile` dan `docker-compose.yml`.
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