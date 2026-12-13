# MyApp v2 — Spring Boot 4.2.0 + AdminLTE 4

Modul pentadbiran: Pengguna, Peranan, Peranan Pengguna, Modul, Capaian Modul, 14 jadual Penyelenggaraan Kod,
Kandungan Laman (Katalog/Post), Komunikasi (Templat & Hantar Emel), Jejak Audit, Log Emel, Tetapan Sistem,
Penjana CRUD, Profil Saya dan Kawalan Akaun.

## Jalankan (pembangunan)

```bash
docker compose up -d        # PostgreSQL 17 (:5432) + Mailpit (SMTP :1025, UI :8025)
export SPRING_PROFILES_ACTIVE=dev
export DB_URL='jdbc:postgresql://localhost:5432/myapp' DB_USER=myapp DB_PASSWORD=myapp
export JWT_SECRET='<rahsia rawak minimum 32 aksara>'
mvn spring-boot:run
```

- Aplikasi: **http://localhost:8084** (port lalai `server.port`; `APP_BASE_URL` mesti sama)
- Emel (Mailpit): http://localhost:8025 ← OTP, aktivasi, reset dan pengesahan emel kelihatan di sini
- Swagger UI: http://localhost:8084/swagger-ui.html (log masuk sebagai ADMIN dahulu)

Profil `dev` (`application-dev.yml`) mematikan cache Thymeleaf, menghantar e-mel ke Mailpit dan
mencetak OTP ke log (`app.mail.dev-log=true`). **Jangan** guna profil itu di production.

## Akaun demo

- `admin` / `admin123` (peranan ADMIN, nampak semua menu)
- `user` / `user123` (peranan PENGGUNA, Dashboard + Profil Saya)

Log masuk guna No. Pengenalan. MFA OTP dihantar ke emel pengguna.

## Laluan awam (tanpa login)

`/`, `/katalog`, `/post`, `/post/{slug}`, `/tentang`, `/daftar`, `/login`, `/login/otp`, `/aktifkan`,
`/lupa-kata-laluan`, `/reset-kata-laluan`, `/sahkan-emel`, `/uploads/**`

## Konfigurasi penting (env)

| Pemboleh ubah | Kegunaan |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Sambungan PostgreSQL |
| `JWT_SECRET` | Rahsia HS256, minimum 32 aksara |
| `APP_BASE_URL` | URL asas dalam pautan e-mel (lalai `http://localhost:8084`) |
| `CORS_ORIGINS` | Origin yang dibenarkan untuk `/api/**` |
| `SESSION_COOKIE_SECURE` | `true` apabila menggunakan HTTPS |
| `CAPTCHA_SITE_KEY`, `CAPTCHA_SECRET` | Cloudflare Turnstile (nilai lalai ialah kunci ujian) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP |
| `FORWARD_HEADERS_STRATEGY` | `framework` HANYA di belakang proksi yang dipercayai |

Rahsia tidak boleh di-commit. Gunakan `run-local.sh` (diabaikan oleh git) atau pemboleh ubah persekitaran.
Contoh selamat untuk di-commit: `run-local.example.sh`.
Rahsia yang pernah dikomit dikesan oleh imbasan gitleaks dalam CI. Langkah putar rahsia ada dalam
`PANDUAN-PUTAR-RAHSIA.md`.

## Operasi & keselamatan

- `app.mail.dev-log` lalai **false** dalam konfigurasi asas; hanya `dev` menghidupkannya.
- Profil `prod` menjalankan `ProdGuard`: aplikasi enggan bermula jika kunci captcha ujian, `dev-log` hidup,
  cookie tidak `secure` atau `JWT_SECRET` lemah.
- Lajur audit pada semua jadual: `id_daftar`, `tarikh_daftar`, `id_kemaskini`, `tarikh_kemaskini`.
- Buka kunci akaun: **Pentadbiran › Kawalan Akaun › ikon buka kunci** (rekod `percubaan_login` dipadam).
- Tukar emel: perlukan kata laluan semasa; emel baharu hanya berkuat kuasa selepas pautan pengesahan diklik.
- Tukar kata laluan menamatkan semua sesi lain pengguna tersebut.
- Gambar muat naik disimpan di `app.upload-dir` (lalai `./uploads`, diabaikan oleh git) dan dihidang di `/uploads/**`.

## Ujian integrasi pangkalan data

CI menjalankan PostgreSQL 17 sebagai service dan menjalankan
`PangkalanDataIntegrasiTest`. Ujian itu memulakan konteks Spring dengan DB sebenar, jadi ia gagal jika
ada migrasi Flyway yang rosak atau entiti tidak sepadan dengan skema (`ddl-auto=validate`).

Jalankan secara tempatan:

```bash
docker compose up -d postgres
export IT_DB_URL='jdbc:postgresql://localhost:5432/myapp' IT_DB_USER=myapp IT_DB_PASSWORD=myapp
mvn -B verify
```

Jika `IT_DB_URL` tidak ditetapkan, ujian itu dilangkau dan baki ujian tetap berjalan. Ujian ini hanya
membaca data; ia tidak memadam atau mengubah rekod.

## Pangkalan data

- Skema diurus **Flyway** (`src/main/resources/db/migration`), Hibernate `ddl-auto=validate`.
- Jangan edit migrasi yang telah dijalankan; tambah `V{n}__...sql` baharu.
- `V2` menggunakan `pgcrypto` untuk hash kata laluan demo (pengguna DB perlu hak mencipta extension).
- Senarai migrasi: `V1` … `V16` (V16: menu Profil/Kawalan Akaun, emel 150 aksara, `token_reset.emel_baharu`).
