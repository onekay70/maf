@echo off
REM ============================================================
REM  run-local.bat  -  jalankan aplikasi dengan rahsia tempatan
REM  Pemboleh ubah di bawah HANYA wujud semasa skrip ini berjalan.
REM  Selepas tutup (atau aplikasi berhenti), semuanya hilang.
REM  INI FAIL CONTOH. Salin kepada run-local.bat dan isi nilai sebenar.
REM ============================================================
setlocal

REM --- Pangkalan data PostgreSQL ---
set "DB_URL=jdbc:postgresql://localhost:5432/myapp"
set "DB_USER=myapp"
set "DB_PASSWORD=tukar-kata-laluan-db"

REM --- Gmail SMTP (guna App Password 16 aksara, TANPA ruang) ---
set "MAIL_HOST=smtp.gmail.com"
set "MAIL_PORT=587"
set "MAIL_USER=nama.kau@gmail.com"
set "MAIL_PASSWORD=abcdefghijklmnop"
set "MAIL_FROM=nama.kau@gmail.com"

REM --- JWT (minimum 32 aksara, rawak) ---
set "JWT_SECRET=tukar-dengan-rahsia-rawak-yang-panjang-min-32-aksara"

REM --- Lain-lain ---
set "APP_BASE_URL=http://localhost:8084"
rem Profil dev: Mailpit (localhost:1025) + log OTP. Buang baris ini untuk guna SMTP sebenar.
set "SPRING_PROFILES_ACTIVE=dev"
set "CORS_ORIGINS=http://localhost:3000,http://localhost:5173"
REM set "CAPTCHA_SITE_KEY=kunci-turnstile-sebenar"
REM set "CAPTCHA_SECRET=rahsia-turnstile-sebenar"

REM Nota: jika kata laluan ada aksara %, tulis %%  (contoh: abc%%123)

cd /d "%~dp0"
echo Memulakan aplikasi...
call mvn clean spring-boot:run

endlocal
pause
