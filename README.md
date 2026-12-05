# MyApp v2 - Spring Boot 4.2.0 + AdminLTE 4

Modul pentadbiran: Pengguna, Peranan, Peranan Pengguna, Modul, Capaian Modul, dan 14 jadual Penyelenggaraan Kod.

## Jalankan
    mvn spring-boot:run
Buka http://localhost:8080  (JDK 21+, perlu internet untuk CDN)

## Akaun demo
- admin / admin123  (peranan ADMIN, nampak semua menu)
- user / user123    (peranan PENGGUNA, hanya Dashboard)
Login guna No. Pengenalan.

## Ciri utama
- Semua jadual ada lajur audit: id_daftar, tarikh_daftar, id_kemaskini, tarikh_kemaskini (diisi automatik oleh Spring Data JPA Auditing).
- Menu sidebar dibina DINAMIK daripada jadual modul + capaian_modul mengikut peranan pengguna.
- Penyelenggaraan Kod: 14 entiti (Agama ... Zon) berkongsi satu controller dan satu set template (KodController + kod/list|form).
- Carian dan pagination pada semua senarai.

## Tambah jenis kod baharu
1. Tambah kelas entiti dalam domain/kod/ (extends KodBase), lihat Agama.java
2. Tambah entri dalam enum KodJenis
3. Tambah modul + capaian dalam menu (melalui skrin Senarai Modul / Capaian Modul)

## Nota
- Lajur tambahan pada modul: url dan ikon (diperlukan untuk menu dinamik).
- Lajur tambahan pada pengguna: kata_laluan dan aktif (diperlukan untuk login).
- Akses sebenar URL dikawal oleh SecurityConfig (/admin/** = ADMIN). Capaian Modul kini mengawal PAPARAN menu sahaja.
- H2 in-memory: data hilang bila restart. Tukar datasource untuk production.
