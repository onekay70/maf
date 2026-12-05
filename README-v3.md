# Naik taraf v3: PostgreSQL 17 + Flyway + Portal

## Cara guna (patch ini)
1. Extract zip ini ke ATAS projek v2 (overwrite fail sedia ada).
2. PADAM fail: src/main/java/com/example/myapp/config/DataInitializer.java
   (seed kini dibuat oleh Flyway V2; fail lama tidak merosakkan tapi tak diperlukan).
3. Jalankan PostgreSQL:   docker compose up -d
4. Jalankan app:          mvn spring-boot:run

## Nota
- Skema diurus Flyway (db/migration). Hibernate ddl-auto=validate: bila tukar entiti, tambah migrasi V3__...sql baharu. JANGAN edit V1/V2 selepas dijalankan.
- V2 guna pgcrypto (CREATE EXTENSION) untuk hash kata laluan demo. Pengguna DB perlu hak mencipta extension (pemilik DB pada PG13+ boleh untuk pgcrypto).
- Tukar sambungan DB melalui env: DB_URL, DB_USER, DB_PASSWORD.
- Versi Flyway diset melalui <flyway.version> dalam pom.xml.
