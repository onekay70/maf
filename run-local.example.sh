#!/usr/bin/env bash
# ============================================================
#  run-local.sh  -  jalankan aplikasi dengan rahsia tempatan (macOS / Linux)
#  Pemboleh ubah di bawah HANYA wujud dalam proses skrip ini.
#  Bila skrip tamat, semuanya hilang. Jalankan dengan ./run-local.sh
#  (JANGAN guna "source run-local.sh", nanti ia kekal dalam terminal).
#  INI FAIL CONTOH. Salin kepada run-local.sh dan isi nilai sebenar.
# ============================================================
set -euo pipefail
cd "$(dirname "$0")"

# --- Pangkalan data PostgreSQL ---
export DB_URL='jdbc:postgresql://localhost:5432/myapp'
export DB_USER='myapp'
export DB_PASSWORD='tukar-kata-laluan-db'

# --- Gmail SMTP (guna App Password 16 aksara, TANPA ruang) ---
export MAIL_HOST='smtp.gmail.com'
export MAIL_PORT='587'
export MAIL_USER='nama.kau@gmail.com'
export MAIL_PASSWORD='abcdefghijklmnop'
export MAIL_FROM='nama.kau@gmail.com'

# --- JWT (minimum 32 aksara, rawak) ---
export JWT_SECRET='tukar-dengan-rahsia-rawak-yang-panjang-min-32-aksara'

# --- Lain-lain ---
export APP_BASE_URL='http://localhost:8084'
# Profil dev: Mailpit (localhost:1025) + log OTP. Buang baris ini untuk guna SMTP sebenar.
export SPRING_PROFILES_ACTIVE='dev'
export CORS_ORIGINS='http://localhost:3000,http://localhost:5173'
# export CAPTCHA_SITE_KEY='kunci-turnstile-sebenar'
# export CAPTCHA_SECRET='rahsia-turnstile-sebenar'

# Nota: nilai dalam petikan tunggal '...' selamat untuk aksara khas ($ & ! %).
# Jika nilai mengandungi petikan tunggal ('), tulis sebagai '\''.

echo "Memulakan aplikasi..."
mvn clean spring-boot:run
