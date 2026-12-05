# MyApp v2 - Spring Boot 4.2.0 + AdminLTE 4

Modul pentadbiran: Pengguna, Peranan, Peranan Pengguna, Modul, Capaian Modul, dan 14 jadual Penyelenggaraan Kod.

## Jalankan
    docker compose up -d        # PostgreSQL 17 + Mailpit (SMTP palsu)
    mvn clean spring-boot:run

- Aplikasi:  http://localhost:8080
- Emel (Mailpit): http://localhost:8025   <- OTP, aktivasi dan reset kelihatan di sini
- Swagger UI: http://localhost:8080/swagger-ui.html  (log masuk sebagai ADMIN dahulu)

## Akaun demo
- admin / admin123  (peranan ADMIN, nampak semua menu)
- user / user123    (peranan PENGGUNA, hanya Dashboard)
Login guna No. Pengenalan.

## Laluan awam (tanpa login)
/ (utama), /katalog, /post, /post/{slug}, /tentang, /daftar, /lupa-kata-laluan, /reset-kata-laluan, /login

## Konfigurasi penting (application.yml / env)
- JWT_SECRET (min 32 aksara), APP_BASE_URL, CORS_ORIGINS, SESSION_COOKIE_SECURE=true (HTTPS)
- CAPTCHA_SITE_KEY / CAPTCHA_SECRET (Cloudflare Turnstile; nilai lalai ialah kunci UJIAN yang sentiasa lulus)
- MAIL_HOST / MAIL_PORT / MAIL_USER / MAIL_PASSWORD / MAIL_FROM
- app.mail.dev-log=true MENCETAK OTP & pautan ke log. WAJIB false di production.
- app.mfa.enabled=false untuk matikan MFA semasa pembangunan.

## Konfigurasi pilihan (application.yml)
app:
  upload-dir: ./uploads          # lokasi gambar muat naik (lalai)
  security:
    max-cubaan: 5                # percubaan gagal sebelum kunci
    kunci-minit: 15              # tempoh kunci

## Buka kunci akaun secara manual (jika perlu)
DELETE FROM percubaan_login WHERE username = 'admin';

## Nota
- Lajur tambahan pada modul: url dan ikon (diperlukan untuk menu dinamik).
- Lajur tambahan pada pengguna: kata_laluan dan aktif (diperlukan untuk login).
- Akses sebenar URL dikawal oleh SecurityConfig (/admin/** = ADMIN). Capaian Modul kini mengawal PAPARAN menu sahaja.
- H2 in-memory: data hilang bila restart. Tukar datasource untuk production.
- Skema diurus Flyway (db/migration). Hibernate ddl-auto=validate: bila tukar entiti, tambah migrasi V3__...sql baharu. JANGAN edit V1/V2 selepas dijalankan.
- V2 guna pgcrypto (CREATE EXTENSION) untuk hash kata laluan demo. Pengguna DB perlu hak mencipta extension (pemilik DB pada PG13+ boleh untuk pgcrypto).
- Tukar sambungan DB melalui env: DB_URL, DB_USER, DB_PASSWORD.
- Versi Flyway diset melalui <flyway.version> dalam pom.xml.

