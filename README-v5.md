# Naik taraf v5: Audit trail, mail logger, Swagger, MFA OTP, captcha, JWT, CORS & sesi

Extract ke atas projek sedia ada (overwrite). Tiada fail perlu dipadam.

## Jalankan
    docker compose up -d        # PostgreSQL 17 + Mailpit (SMTP palsu)
    mvn clean spring-boot:run

- Aplikasi:  http://localhost:8080
- Emel (Mailpit): http://localhost:8025   <- OTP, aktivasi dan reset kelihatan di sini
- Swagger UI: http://localhost:8080/swagger-ui.html  (log masuk sebagai ADMIN dahulu)

## Aliran log masuk web
kata laluan + captcha -> OTP emel 6 digit (5 minit, maks 5 cubaan) -> /dashboard

## Aliran API (JWT)
1. POST /api/auth/login {username,password}  -> {mfaRequired:true, rujukan}
2. POST /api/auth/verify-otp {rujukan, otp}  -> {accessToken}
3. Swagger: butang Authorize, tampal accessToken. Semua /api/v1/** perlukan peranan ADMIN.

## Konfigurasi penting (application.yml / env)
- JWT_SECRET (min 32 aksara), APP_BASE_URL, CORS_ORIGINS, SESSION_COOKIE_SECURE=true (HTTPS)
- CAPTCHA_SITE_KEY / CAPTCHA_SECRET (Cloudflare Turnstile; nilai lalai ialah kunci UJIAN yang sentiasa lulus)
- MAIL_HOST / MAIL_PORT / MAIL_USER / MAIL_PASSWORD / MAIL_FROM
- app.mail.dev-log=true MENCETAK OTP & pautan ke log. WAJIB false di production.
- app.mfa.enabled=false untuk matikan MFA semasa pembangunan.

## Perubahan tingkah laku
- Pendaftaran awam kini mencipta akaun TIDAK aktif; pengguna mesti klik pautan dalam emel (/aktifkan).
- Setiap CREATE/UPDATE/DELETE entiti (web DAN API) direkod dalam jejak_audit; log masuk/keluar/gagal juga.
- Setiap emel (aktivasi, reset, OTP) direkod dalam log_emel (BERJAYA/GAGAL/DILANGKAU). Kandungan/OTP tidak disimpan.
- Menu admin baharu: Jejak Audit, Log Emel, Dokumentasi API.

## Had yang diketahui
- Jejak audit UPDATE menyimpan nilai TERKINI sahaja (bukan beza lama/baru).
- Captcha tidak dikenakan pada /api/auth/login (API). Tiada had kadar (rate limit) / kunci akaun selepas banyak kata laluan salah.
- JWT tidak boleh ditarik balik sebelum tamat (60 min); tiada refresh token.
- IP direkod daripada remoteAddr; di belakang reverse proxy, konfigurasikan server.forward-headers-strategy.
- Tiada cara "hantar semula emel aktivasi" lagi.
