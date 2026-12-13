# MyApp v2 — Spring Boot 4.2.0 + AdminLTE 4

Modul pentadbiran: Dashboard, Profil Saya, Pengguna, Peranan, Peranan Pengguna, Kawalan Akaun, Modul,
Capaian Modul, 14 jadual Penyelenggaraan Kod, Kandungan Laman (Katalog/Post), Komunikasi (Hantar Emel,
Templat Emel, Log Emel), Jejak Audit, Tetapan Sistem dan Penjana CRUD. Menu disusun dalam kumpulan
Pengurusan Pengguna, Kandungan Laman, Penyelenggaraan Kod, Komunikasi, Laporan & Audit dan Sistem.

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

Maven tidak dipasang? Guna `./mvnw` (macOS/Linux) atau `mvnw.cmd` (Windows). Versi Maven dikunci
dalam `.mvn/wrapper/maven-wrapper.properties`, jadi build sama pada semua mesin dan pada CI.

Profil `dev` (`application-dev.yml`) mematikan cache Thymeleaf, menghantar e-mel ke Mailpit dan
mencetak OTP ke log (`app.mail.dev-log=true`). **Jangan** guna profil itu di production.

## Docker (produksi)

`Dockerfile` membina JAR dalam peringkat Maven, kemudian menyalinnya ke imej JRE Alpine yang kecil.
Imej berjalan sebagai pengguna bukan root dengan profil `prod` dan pendedahan port `8084`.

```bash
docker build -t myapp:0.0.4 .
docker run --rm -p 8084:8084 --env-file .env -v myapp-uploads:/app/uploads myapp:0.0.4
```

Isi `.env` (jangan commit) dengan nilai sebenar:

```
DB_URL=jdbc:postgresql://host-db:5432/myapp
DB_USER=myapp
DB_PASSWORD=...
JWT_SECRET=...            # minimum 32 aksara rawak
APP_BASE_URL=https://domain-anda
MAIL_HOST=smtp.gmail.com MAIL_PORT=587 MAIL_USER=... MAIL_PASSWORD=... MAIL_FROM=...
CAPTCHA_SITE_KEY=... CAPTCHA_SECRET=...
SESSION_COOKIE_SECURE=true   # wajib bila guna HTTPS
```

- Imej menjalankan profil `prod`: akaun demo berkata laluan lalai menghalang permulaan (`ProdAkaunGuard`),
  dan penjana CRUD serta Swagger dimatikan.
- Gambar muat naik disimpan dalam volum `/app/uploads` (`APP_UPLOAD_DIR`). Tanpa volum, gambar hilang
  bila kontena dibuang.
- `HEALTHCHECK` memanggil `/actuator/health`. Sambungkan proksi (Nginx/Cloudflare) ke port `8084`
  dan tetapkan `FORWARD_HEADERS_STRATEGY=framework`.
- Ujian integrasi tidak dijalankan semasa bina imej (`-DskipTests`). Jalankan `mvn -B verify` dahulu.

## Docker Compose (produksi)

`docker-compose.prod.yml` menjalankan servis `app` (dibina dari `Dockerfile`) bersama PostgreSQL 17.

```bash
cp env.contoh .env      # kemudian isi nilai sebenar
# JWT_SECRET boleh dijana dengan: openssl rand -base64 48
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml logs -f app
```

- Dua volum kekal: `pgdata-prod` untuk data PostgreSQL dan `uploads-prod` untuk gambar (`/app/uploads`).
- PostgreSQL tiada port terbuka. Aplikasi menyambung melalui nama servis `postgres` dalam rangkaian compose.
- Aplikasi hanya bermula selepas PostgreSQL lulus health check (`pg_isready`).
- Compose berhenti dengan mesej jelas jika `POSTGRES_PASSWORD` atau `JWT_SECRET` kosong dalam `.env`.
- Hentikan dengan `docker compose -f docker-compose.prod.yml down`. Volum kekal, jadi data selamat.
  Tambah `-v` hanya bila data memang mahu dibuang.
- Untuk pembangunan, kekalkan `docker-compose.yml` (PostgreSQL + Mailpit). Jangan campur kedua-dua fail.

## Akaun demo

- `admin` / `admin123` (peranan ADMIN, nampak semua menu)
- `user` / `user123` (peranan PENGGUNA, Dashboard + Profil Saya)

Log masuk guna No. Pengenalan. MFA OTP dihantar ke emel pengguna.
Akaun demo `admin` (`admin123`) dan `user` (`user123`) yang masih menggunakan kata laluan lalai ditanda
oleh migrasi `V20`/`V21`. Akaun itu mesti tukar kata laluan dahulu selepas log masuk sebelum boleh
membuka halaman lain.

### Akaun demo di production

Profil `prod` menjalankan `ProdAkaunGuard` selepas Flyway. Aplikasi enggan bermula jika `admin` masih
menggunakan `admin123` atau `user` masih menggunakan `user123`. Mesej ralat menyebut akaun yang gagal.

Cara membetulkannya:

1. Tukar kata laluan akaun itu terus dalam pangkalan data (pgcrypto dipasang oleh `V2`):

   ```sql
   UPDATE pengguna
   SET kata_laluan = crypt('KataLaluanBaharu#2026', gen_salt('bf', 10)),
       mesti_tukar_kata_laluan = FALSE
   WHERE no_pengenalan = 'admin';   -- ulang untuk 'user'
   ```

2. Atau padam akaun demo melalui **Sistem › Pengguna** jika akaun itu tidak diperlukan.
3. Mulakan semula aplikasi. `ProdAkaunGuard` akan lulus jika tiada akaun demo berguna kata laluan lalai.

Untuk membuka aplikasi sementara tanpa membaiki data, tetapkan `APP_PRODGUARD_MODE=warn`. Mod itu hanya
mencatat amaran dalam log. Jangan biarkan tetapan itu kekal. Uji log masuk sekali selepas menukar kata laluan.

## Susunan menu

| Susunan | Menu | Isi |
|---|---|---|
| 1 | Dashboard (`/dashboard`) | Ringkasan untuk semua peranan |
| 2 | Profil Saya (`/admin/profil`) | Untuk semua peranan, termasuk PENGGUNA |
| 10 | Pengurusan Pengguna | Pengguna, Peranan, Peranan Pengguna, Kawalan Akaun |
| 20 | Kandungan Laman | Katalog, Post |
| 30 | Penyelenggaraan Kod | Satu halaman; jenis kod dipilih di dalam halaman |
| 40 | Komunikasi | Hantar Emel, Templat Emel, Log Emel |
| 50 | Laporan & Audit | Jejak Audit |
| 60 | Sistem | Modul, Capaian Modul, Tetapan Sistem, Penjana CRUD, Sokongan Pengguna, Dokumentasi API |

Kumpulan seperti Pengurusan Pengguna dan Sistem ialah menu induk. Ia hanya dipaparkan jika ada anak
yang dibenarkan untuk peranan aktif. Peranan PENGGUNA hanya nampak Dashboard dan Profil Saya.
Pengguna biasa tidak nampak kad Direktori Modul pada dashboard kerana tiada kumpulan menu untuknya.

## Cara tambah modul

1. Log masuk sebagai ADMIN, kemudian buka **Sistem › Penjana CRUD**.
2. Isi maklumat modul dan lajur, atau import struktur jadual:
   - tampal `CREATE TABLE` untuk jadual baharu, atau
   - masukkan nama jadual sedia ada dan tekan **Import ke borang**.
3. Untuk jadual sedia ada, jadual mesti ada `id BIGINT` (identity atau sequence) dan lajur audit
   `id_daftar`, `tarikh_daftar`, `id_kemaskini`, `tarikh_kemaskini`. Penjana menyemak jenis lajur
   supaya entiti lulus `ddl-auto=validate`, dan tidak menjana `CREATE TABLE`.
   Lajur kunci asing (`REFERENCES jadual(id)` atau `FOREIGN KEY ... REFERENCES ...`) dikesan automatik.
   Lajur itu mesti `BIGINT`/`LONG`. Borang yang dijana memaparkan menu turun dengan pilihan daripada
   jadual rujukan (lajur teks pertama, maksimum 500 baris).
4. Tekan **Pratonton fail** untuk semak semua fail sebelum menulis.
5. Muat turun ZIP, atau tekan **Jana & tulis ke projek**. Tulis terus memerlukan
   `APP_GENERATOR_ENABLED=true` dan `APP_GENERATOR_PROJECT_DIR`; profil prod mengunci ciri ini.
6. Mulakan semula aplikasi supaya Flyway berjalan dan kelas baharu dimuatkan.
7. Beri capaian peranan lain melalui **Sistem › Capaian Modul**.
8. Jalankan `mvn -B test`. Setiap modul dijana bersama ujian asap Controller.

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
| `AUDIT_RETENTION_DAYS` | Padam jejak audit lebih lama daripada bilangan hari ini. `0` (lalai) = simpan selamanya |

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
- Profil `prod` enggan bermula jika akaun demo `admin` masih menggunakan `admin123` atau `user` masih
  menggunakan `user123` (`ProdAkaunGuard`). Lihat **Akaun demo di production** untuk langkah pembetulan.
- Gambar muat naik disimpan di `app.upload-dir` (lalai `./uploads`, diabaikan oleh git) dan dihidang di `/uploads/**`.
- Health check: `GET /actuator/health` (awam, tanpa butiran). Hanya endpoint `health` didedahkan.
- Jejak audit disimpan selamanya secara lalai. Tetapkan `AUDIT_RETENTION_DAYS` (cth. `365`) untuk
  memadam rekod lama semasa pembersihan harian 03:30. Uji pada pangkalan data salinan dahulu.
- Sandaran dan pemulihan: lihat `PANDUAN-BACKUP.md`.
- Imbasan CVE kebergantungan: `mvn -Pscan org.owasp:dependency-check-maven:check` (laporan dalam
  `target/`). Aliran kerja `imbasan-kebergantungan` menjalankannya setiap Isnin. Dependabot membuka
  PR kemas kini setiap minggu.
- Ujian hujung-ke-hujung pelayar: lihat `e2e/` (Playwright dengan Chrome sedia ada).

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

## Ujian hujung-ke-hujung (pelayar)

`e2e/` mengandungi ujian Playwright yang membuka Chrome sebenar. Ia menyemak halaman log masuk,
kata laluan salah, paksaan tukar kata laluan akaun demo dan `/actuator/health`.

```bash
cd e2e && npm install
cd ..
# aplikasi mesti berjalan pada 127.0.0.1:8087 dengan captcha dan MFA dimatikan
BASE_URL=http://127.0.0.1:8087 node e2e/ujian-asas.mjs
```

Ujian ini menukar kata laluan `admin` dalam pangkalan data yang digunakan. Jalankan pada pangkalan
data ujian, bukan production. Kata laluan lalai boleh ditukar dengan `E2E_ADMIN_LALUAN` dan
`E2E_ADMIN_LALUAN_BAHARU`.

## Pangkalan data

- Skema diurus **Flyway** (`src/main/resources/db/migration`), Hibernate `ddl-auto=validate`.
- Jangan edit migrasi yang telah dijalankan; tambah `V{n}__...sql` baharu.
- `V2` menggunakan `pgcrypto` untuk hash kata laluan demo (pengguna DB perlu hak mencipta extension).
- Senarai migrasi: `V1` … `V21`. Versi terkini:
  - `V16`: menu Profil/Kawalan Akaun, emel 150 aksara, `token_reset.emel_baharu`.
  - `V17`: buang menu Profil sementara.
  - `V18`: satu menu Penyelenggaraan Kod (`/admin/kod`).
  - `V19`: susun semula menu, Profil Saya untuk semua peranan, kumpulan Laporan & Audit dan Sistem.
  - `V20`: lajur `mesti_tukar_kata_laluan`; akaun `admin` yang masih guna `admin123` mesti tukar kata laluan.
  - `V21`: akaun demo `user` yang masih guna `user123` juga mesti tukar kata laluan.
