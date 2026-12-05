#!/usr/bin/env bash
# ============================================================
#  run-local.sh  -  jalankan aplikasi dengan rahsia tempatan (macOS / Linux)
#  Pemboleh ubah di bawah HANYA wujud dalam proses skrip ini.
#  Bila skrip tamat, semuanya hilang. Jalankan dengan ./run-local.sh
#  (JANGAN guna "source run-local.sh", nanti ia kekal dalam terminal).
#  FAIL INI JANGAN DI-COMMIT KE GIT.
# ============================================================
set -euo pipefail
cd "$(dirname "$0")"

# --- Pangkalan data PostgreSQL ---
export DB_URL='jdbc:postgresql://localhost:5432/myapp'
export DB_USER='postgres'
export DB_PASSWORD='root'

# --- Gmail SMTP (guna App Password 16 aksara, TANPA ruang) ---
export MAIL_HOST='smtp.gmail.com'
export MAIL_PORT='587'
export MAIL_USER='samara.webapps@gmail.com'
export MAIL_PASSWORD='nnvfegqaqapefyun'
export MAIL_FROM='samara.webapps@gmail.com'

# --- JWT (minimum 32 aksara, rawak) ---
export JWT_SECRET='hL9ROU2e2k{qIPnsFGFv=$O+Fm^#ZNM15Z@}#&6%9ia'

# --- Lain-lain ---
export APP_BASE_URL='http://localhost:8080'
export CORS_ORIGINS='http://localhost:3000,http://localhost:5173'
# export CAPTCHA_SITE_KEY='kunci-turnstile-sebenar'
# export CAPTCHA_SECRET='rahsia-turnstile-sebenar'

# Nota: nilai dalam petikan tunggal '...' selamat untuk aksara khas ($ & ! %).
# Jika nilai mengandungi petikan tunggal ('), tulis sebagai '\''.

echo "Memulakan aplikasi..."
mvn clean spring-boot:run
