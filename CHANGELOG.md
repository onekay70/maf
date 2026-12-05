# Changelog

Semua perubahan ketara pada projek **MyApp** (Spring Boot 4.2.0 + AdminLTE 4) direkod di sini.
Versi terbaru di atas. Setiap versi (v3 dan seterusnya) dihantar sebagai *patch* yang di-extract ke atas projek sedia ada.

---

## v15 — v14 berfungsi sepenuhnya, pengesahan emel, hardening konfigurasi

### Diperbaiki
- **Buka kunci akaun** kini benar-benar memadam rekod `percubaan_login` (sebelum ini `save()` kosong = no-op). Skrin Kawalan Akaun memaparkan bilangan cubaan gagal dan masa kunci, serta butang buka kunci.
- **Profil Saya & Kawalan Akaun** kini ada menu dan capaian (migrasi V16): Profil untuk **semua** peranan, Kawalan Akaun untuk ADMIN — sebelum ini tiada menu dan pengguna bukan-ADMIN menerima 403.
- **Audit Profil** merekod argumen yang betul: `UBAH_PROFIL` / `TUKAR_KATA_LALUAN`, entiti `PENGGUNA` (sebelum ini nama pengguna masuk ke lajur `tindakan`).
- **`MAIL_HOST` / `MAIL_PORT`** kini dihormati; profil `dev` menghantar ke Mailpit (`localhost:1025`).
- **`app.base-url`** lalai `http://localhost:8084` (sepadan `server.port`); sebelum ini 8080.
- **ProdGuard** menyemak `app.captcha.secret` (nama sifat yang betul) — kunci ujian tidak lagi terlepas ke production.
- Had panjang emel diselaraskan 150 aksara pada entiti, DB dan borang (sebelum ini 101–150 aksara menyebabkan ralat 500).
- Cache Thymeleaf dihidupkan secara lalai; hanya profil `dev` mematikannya.
- `app.mail.dev-log` lalai **false**; hanya profil `dev` menghidupkannya.
- Hierarki modul: kitaran disekat semasa simpan dan traversal menu dihadkan 20 aras (elak gelung tak terhingga).
- Kadar had & audit kini boleh menggunakan IP sebenar melalui `FORWARD_HEADERS_STRATEGY` (lalai `none`).

### Ditambah
- **Pengesahan tukar emel**: perlukan kata laluan semasa; token 30 minit dihantar ke emel **baharu** (`token_reset.emel_baharu`, templat `emel/tukar-emel`); emel lama kekal sehingga disahkan.
- **Penamatan sesi**: tukar kata laluan menamatkan sesi lain; nyahaktif akaun menamatkan semua sesi (SessionRegistry).
- **Pembersihan berjadual** (03:30) untuk OTP, token dan rekod kunci yang tamat.
- **Ujian unit** (12) untuk audit profil, pengesahan emel, ProdGuard, hierarki menu dan slug; CI GitHub Actions (`mvn verify`).
- `.gitattributes`; `uploads/` dan `run-local.sh` diabaikan oleh git.

### Keselamatan
- `run-local.sh` (rahsia sebenar) tidak lagi di-track. **Putar semula** Gmail App Password, `JWT_SECRET` dan kata laluan DB kerana nilainya masih ada dalam sejarah git.

### Migrasi
- `V16__menu_profil_kawalan_dan_emel.sql`.

### Belum dilaksanakan (fasa seterusnya)
- CSP `enforce` + SRI/pin versi CDN, JWT `token_version`/refresh, cache menu/peranan, templat ralat tersuai, penulisan semula sejarah git.

## v14 — Skrin Profil + tukar kata laluan + kawalan akaun

### Ditambah
- **Profil Saya** (`/admin/profil`): sunting nama, emel dan telefon sendiri; tukar kata laluan sendiri (semak kata laluan semasa, sahkan padan, mesti berbeza daripada semasa). Direkod dalam Jejak Audit (`UBAH_PROFIL`, `TUKAR_KATA_LALUAN`).
- **Kawalan Akaun** (`/admin/kawalan-akaun`): senarai pengguna dengan status, percubaan gagal dan masa dikunci; butang buka kunci, nyahaktif dan aktifkan. Hanya ADMIN. Direkod dalam Jejak Audit (`BUKA_KUNCI`, `NYAHAKTIF_AKAUN`, `AKTIFKAN_AKAUN`).
- Migrasi `V15__profil_dan_kawalan_akaun.sql` (indeks tambahan pada pengguna aktif).

### Nota
- Tukar kata laluan tidak memaksa log keluar sesi lain (belum dilaksanakan).
- Nyahaktif akaun tidak memutuskan sesi yang sedang hidup (perlu log keluar).

## v13 — Hardening production + Tetapan Sistem

### Ditambah
- **Profil `prod`** (`application-prod.yml`): cookie sesi `secure`/`httpOnly`/`SameSite=Lax`, ralat tidak membocorkan butiran, `dev-log` dimatikan, penulisan penjana dimatikan, Swagger dimatikan, penjana dan Swagger **dikunci mati** (`app.fitur.paksa-mati`).
- **Tetapan Sistem** (`Pentadbiran › Tetapan Sistem`): suis YA/TIDAK untuk Penjana CRUD, Swagger dan Sokongan Pengguna (jadual `tetapan_sistem`, cache 30 saat, direkod dalam Jejak Audit `UBAH_TETAPAN`). Fungsi aktif hanya jika suis YA **dan** tidak dikunci oleh konfigurasi pelayan. Gagal baca DB = mati (fail-closed).
- **ProdGuard**: dalam profil `prod`, aplikasi enggan bermula jika kunci captcha ialah kunci ujian, `dev-log` hidup, cookie tidak `secure` atau rahsia JWT lemah.
- **Header keselamatan**: Referrer-Policy, Permissions-Policy, COOP dan CSP (lalai report-only, boleh `enforce`).
- **Had kadar** untuk POST login, daftar, lupa/reset kata laluan, pengaktifan dan `/api/auth` (lalai 30/min/IP/laluan; 429 + Retry-After).
- `PANDUAN-HARDENING.md`: pemboleh ubah persekitaran, cara membuka fungsi di prod, langkah CSP, SRI dan penguncian versi CDN.

### Migrasi
- `V14__tetapan_sistem.sql`.

### Nota
- SRI dan penguncian versi CDN ialah langkah manual (lihat panduan).
- Had kadar dalam memori (setiap instans); untuk beberapa instans gunakan Redis/gateway.
- Semak sifat `app.fitur.sokongan-laluan` supaya sepadan dengan URL skrin sokongan sebenar.

## v12 — Penjana CRUD

### Ditambah
- **Penjana CRUD** (`Pentadbiran › Penjana CRUD`, `/admin/penjana`): tentukan struktur jadual melalui borang lajur **atau** tampal `CREATE TABLE` (PostgreSQL) dan import ke borang. Jenis: teks pendek/panjang, integer, bigint, perpuluhan, boolean, tarikh, tarikh+masa; pilihan wajib, unik, papar dalam senarai, boleh dicari.
- Fail yang dijana bagi setiap modul (dalam folder baharu `modul/{nama}/`):
  - Java: `Entity` (extends `Auditable`), `Repository` (carian + semakan unik), `Form` (pengesahan), `Service`, `Controller`, dan pilihan `ApiController` (Swagger).
  - Templat Thymeleaf `list.html` dan `form.html` mengikut gaya sedia ada.
  - Migrasi Flyway `V{n}__modul_{nama}.sql` (jadual + lajur audit, dan pilihan menu + capaian ADMIN; boleh ditempatkan sebagai submodul di bawah kumpulan menu sedia ada).
- Pratonton kandungan semua fail sebelum menjana; **Muat turun ZIP** atau **tulis terus ke projek**.
- Templat kod (`src/main/resources/penjana/*.tpl`) boleh disunting untuk mengubah gaya kod yang dijana.
- Pengesahan: nama entiti/jadual/kod modul tidak bertindih dengan yang sedia ada (entiti JPA, jadual pangkalan data, modul, folder projek), kata terpelihara SQL/Java ditolak, URL modul sedia ada dikhaskan.

### Keselamatan
- Hanya **peranan aktif ADMIN** (tidak boleh dilepaskan melalui Capaian Modul).
- Penulisan terus **dimatikan secara lalai**. Hidupkan semasa pembangunan: `APP_GENERATOR_ENABLED=true`, `APP_GENERATOR_PROJECT_DIR=/laluan/projek`. Jangan hidupkan di production.
- Tidak menulis ganti fail sedia ada (batal keseluruhan jika ada konflik); laluan dihadkan di dalam folder projek; semua pengecam disahkan dengan senarai putih.
- Setiap penjanaan direkod dalam Jejak Audit (`JANA_MODUL`).

### Migrasi
- `V13__menu_penjana_crud.sql`.

### Had
- Hubungan FK / `@ManyToOne` tidak dijana (tambah secara manual). Perubahan jadual selepas dijana perlu migrasi `V{n}` baharu.
- Parser DDL ringkas: kekangan, indeks dan jenis luar senarai dilangkau/ditolak dengan mesej.
- Kelas baharu hanya aktif selepas aplikasi dimulakan semula.

## v11 — Hantar emel dari sistem + templat emel boleh diurus

### Ditambah
- **Templat Emel** (`/admin/komunikasi/templat`): tambah, edit, padam, carian, aktif/tidak aktif. Format TEKS atau HTML. Pemegang tempat `{{nama}}`, `{{noPengenalan}}`, `{{emel}}`, `{{tarikh}}`. Pratonton dalam modal. 5 templat asas disediakan (Selamat datang, Pengumuman, Notis penyelenggaraan, Peringatan kemas kini, Terima kasih).
- **Hantar Emel** (`/admin/komunikasi/hantar`): pilih templat (pilihan) lalu sunting; penerima daripada tiga sumber yang digabungkan dan dinyahduplikasi: semua pengguna aktif dalam satu peranan, pengguna terpilih (dengan tapisan), dan alamat emel lain. Pratonton, pengesahan sebelum hantar, had penerima (`app.mail.had-penerima`, lalai 100).
- Setiap emel direkod dalam **Log Emel** (jenis KOMUNIKASI); setiap penghantaran direkod dalam **Jejak Audit** (`HANTAR_EMEL`). Perubahan templat direkod melalui audit entiti.
- **Swagger:** `/api/v1/emel-templat` (CRUD), `/api/v1/komunikasi/hantar` dan `/pratonton`.
- Menu baharu: *Komunikasi* › *Hantar Emel*, *Templat Emel*.

### v10.1 (tampal di bawah seksyen v10)
- Peranan kini dibaca daripada database setiap permintaan (bukan daripada authorities sesi log masuk): peranan baharu berkuat kuasa serta-merta; peranan yang dibuang atau akaun yang dinyahaktifkan terhenti serta-merta. Swagger menggunakan peranan aktif (bukan hasRole).

## v10 — Pilih berbilang peranan (checkbox), peranan terakhir, sokongan pengguna

### Ditambah
- **Berbilang peranan melalui checkbox:** borang Pengguna kini ada senarai checkbox peranan (wajib pilih sekurang-kurangnya satu). Perubahan disegerakkan ke jadual `pengguna_peranan` (tambah/buang). Pentadbir tidak boleh membuang peranan ADMIN atau menyahaktifkan akaun sendiri.
- **Peranan terakhir:** log masuk terus menggunakan peranan aktif terakhir (jadual `pilihan_pengguna`). Halaman Pilih Peranan hanya muncul jika belum ada pilihan terakhir yang sah. Penukaran melalui sidebar disimpan.
- **Sokongan pengguna** (`/admin/sokongan`): pentadbir (peranan aktif ADMIN) log masuk sebagai pengguna lain dengan menaip No. Pengenalan atau memilih dari senarai. **Sebab wajib** (5–200 aksara). Akaun ADMIN, akaun sendiri dan akaun tidak aktif tidak boleh disokong.
  - Sepanduk kuning "Mod sokongan" dengan butang **Tamat sokongan** pada setiap halaman.
  - Semua tindakan direkod atas nama pentadbir: lajur audit (`id_daftar`, `id_kemaskini`) dan Jejak Audit memaparkan `admin (sokongan: pengguna)`. Mula dan tamat direkod sebagai `SOKONGAN_MULA` / `SOKONGAN_TAMAT`.
  - Peranan terakhir pengguna yang disokong tidak diubah oleh sesi sokongan.

### Migrasi
- `V11__sokongan_dan_peranan_terakhir.sql`: `pilihan_pengguna`; menu *Sokongan Pengguna* (ADMIN).

### Nota
- OTP tidak diminta semasa memulakan sokongan (pentadbir sudah disahkan). Log keluar semasa mod sokongan direkod sebagai pengguna yang disokong.

## v9 — Akses URL ikut Capaian Modul, hierarki kod, peranan aktif

### Ditambah
- **Kawalan akses URL:** `/admin/**` kini dikawal oleh **Capaian Modul** bagi **peranan aktif**. URL dibenarkan jika ia sama dengan, atau di bawah, URL modul yang peranan itu ada capaian (cth. capaian `/admin/kod/daerah` membenarkan `/admin/kod/daerah/new`). Peranan aktif **ADMIN** sentiasa dibenarkan (jaring keselamatan). Swagger (`/swagger-ui.html`, `/v3/api-docs`) kekal ADMIN sahaja; REST API kekal berasaskan JWT + peranan ADMIN.
- **Hierarki kod:** Negeri › Daerah › Mukim dan Poskod › Bandar. Lajur `id_induk` (FK) pada `kod_daerah`, `kod_mukim`, `kod_bandar`. Borang kod memaparkan **dropdown berantai** (cth. Mukim: Negeri → Daerah); pilihan terakhir disimpan sebagai induk. Senarai kod memaparkan lajur induk. Endpoint `GET /admin/kod/{jenis}/pilihan/{ancestor}?induk=ID` dan `GET /api/v1/kod/{jenis}/pilihan`.
- **Peranan aktif:** pengguna berbilang peranan memilih peranan selepas log masuk (`/pilih-peranan`) dan boleh menukarnya melalui dropdown di sidebar. **Menu dan akses URL hanya mengikut peranan aktif**, jadi menu antara peranan tidak bercampur. Penukaran direkod dalam audit (`TUKAR_PERANAN`).
- API kod menyokong `idInduk`; `GET /api/v1/kod` kini memulangkan jenis beserta induknya.

### Diubah
- Dashboard (statistik dan carta ADMIN) mengikut peranan aktif.
- `KodService` ditanda `@Repository` supaya ralat padam rekod yang masih mempunyai anak dipaparkan sebagai mesej mesra (409 di API).

### Migrasi
- `V10__hierarki_kod.sql`: lajur `id_induk` + data contoh (Negeri/Daerah/Mukim, Poskod/Bandar). Nombor V10 dipilih untuk mengelak pertembungan dengan migrasi V7–V9 lain.

### Nota
- Hubungan induk ditetapkan dalam enum `KodJenis` (parameter ke-4). Untuk menambah hubungan baharu (cth. Negara › Negeri): tambah lajur melalui migrasi, medan `induk` pada entiti, dan tukar enum.
- "Poskod › Bandar" diikuti secara literal (induk Bandar = Poskod). Jika model sebenar anda ialah Bandar › Poskod, tukar dalam enum dan migrasi.

## v8 — Captcha ikut tema, intensiti kaca, audit beza nilai, kunci akaun, urus Katalog & Post

### Ditambah
- **Captcha ikut tema:** widget Turnstile dirender secara eksplisit dengan tema semasa dan dirender semula bila tema ditukar.
- **Intensiti kaca:** butang di navbar (admin dan awam) dengan pilihan Mati / Nipis / Sederhana (lalai) / Tebal. Disimpan dalam `localStorage` (`glass`).
- **Audit beza nilai:** butiran UPDATE memaparkan `medan: lama → baru`; CREATE dan DELETE senaraikan semua nilai. Kata laluan dan token dipaparkan sebagai `***`. Perubahan pada lajur audit sahaja tidak direkod.
- **Had percubaan log masuk:** 5 kata laluan salah → akaun dikunci 15 minit (`app.security.max-cubaan`, `app.security.kunci-minit`). Kaunter reset bila berjaya atau selepas 30 minit tanpa percubaan. Direkod sebagai `AKAUN_DIKUNCI`. API pulangkan HTTP 423.
- **Urus Katalog dan Post:** skrin CRUD penuh (menu *Kandungan Laman*) dengan carian, pagination dan lajur audit.
- **Muat naik gambar:** disimpan di `app.upload-dir` (lalai `./uploads`), dihidang di `/uploads/**`. Pratonton, pilihan buang gambar, atau tampal URL. Maksimum 5MB; jenis disahkan melalui magic bytes (JPG, PNG, GIF, WEBP); nama fail dijana sistem.
- **API Swagger:** CRUD `/api/v1/katalog` dan `/api/v1/post`, termasuk `POST .../{id}/imej` untuk muat naik.
- Slug post dijana daripada tajuk dan dijadikan unik (`-2`, `-3`, ...).

### Migrasi
- `V6__kunci_akaun_dan_kandungan.sql`: jadual `percubaan_login`; menu *Kandungan Laman*, *Urus Katalog*, *Urus Post* dengan capaian ADMIN.

### Perlu dibuat
- Tambah `uploads/` dalam `.gitignore`.

### Had diketahui
- Mesej "akaun dikunci" hanya muncul untuk akaun sebenar (mendedahkan akaun wujud).
- Belum ada butang buka kunci di UI. Manual: `DELETE FROM percubaan_login WHERE username = '...';`
- Gambar disimpan di cakera setempat; untuk berbilang pelayan perlu storan kongsi (cth. S3).
- Audit nilai lama bergantung pada Hibernate memuatkan relasi `@ManyToOne` sebelum `@PostLoad`.

---

## v7 — Tema kaca (glassmorphism) ala iOS

### Ditambah
- `fragments/glass.html`: semua CSS tema kaca di satu tempat (latar bertompok warna, kad/navbar/sidebar lutsinar dengan `backdrop-filter`, butang pil, input bulat, hero gradien).
- Pembolehubah boleh laras: `--glass-blur`, `--glass-bg`, `--radius-lg`, `--blob1..3`.
- Sandaran untuk pelayar tanpa `backdrop-filter` dan untuk `prefers-reduced-transparency`.

### Nota
- Buang tema kaca: padam baris `th:replace="~{fragments/glass :: style}"` dalam kedua-dua layout.

---

## v6 — Tema gelap menyeluruh, auth dalam layout awam, sidebar, Swagger dalam AdminLTE

### Diubah
- Tema lalai **gelap**; pilihan dikongsi melalui `localStorage` (`theme`) merentas laman awam, auth dan admin. Butang tukar tema ditambah di navbar admin.
- Login, daftar, lupa kata laluan, reset dan OTP kini guna layout awam (header + footer).
- Menu sidebar panjang dibungkus supaya tidak bertindih dengan anak panah.

### Ditambah
- `/admin/api-docs`: Swagger UI dibenamkan dalam layout AdminLTE (`/swagger-ui.html` masih ada sebagai paparan penuh). Mod gelap guna penyongsangan warna CSS.

### Migrasi
- `V5__swagger_dalam_layout.sql`: menu *Dokumentasi API* menuju ke `/admin/api-docs`.

---

## v5 — Audit trail, mail logger, Swagger, MFA OTP, captcha, JWT, CORS dan sesi

### Ditambah
- **Jejak audit:** CREATE / UPDATE / DELETE semua entiti (web dan API) serta log masuk / keluar / gagal. Skrin admin *Jejak Audit*.
- **Log emel:** setiap emel direkod (BERJAYA / GAGAL / DILANGKAU); kandungan dan OTP tidak disimpan. Skrin admin *Log Emel*.
- **Emel:** pengaktifan akaun, reset kata laluan, OTP (templat HTML, dihantar melalui SMTP).
- **MFA OTP:** kod 6 digit melalui emel, sah 5 minit, maksimum 5 cubaan, hantar semula selepas 60 saat.
- **Captcha:** Cloudflare Turnstile pada login, daftar dan lupa kata laluan (kunci lalai ialah kunci ujian).
- **Swagger (springdoc 3.2.1):** API `/api/v1/**` untuk pengguna, peranan, peranan-pengguna, modul, capaian-modul, 14 jenis kod, jejak-audit dan log-emel. Peranan ADMIN sahaja.
- **JWT:** `POST /api/auth/login` → `POST /api/auth/verify-otp` → bearer token (HS256, 60 minit). Rantai keselamatan API berasingan, stateless.
- **CORS** (`app.cors.allowed-origins`) dan **sesi** (tamat 30 minit, cookie HttpOnly + SameSite=Lax, perlindungan session fixation, maksimum 3 sesi serentak).
- Docker Compose: tambah **Mailpit** (SMTP palsu, UI di `http://localhost:8025`).

### Diubah
- Pendaftaran awam mencipta akaun **tidak aktif**; pengguna mesti klik pautan dalam emel (`/aktifkan`).

### Migrasi
- `V4__audit_emel_otp.sql`: `jejak_audit`, `log_emel`, `otp`, lajur `token_reset.jenis`, menu admin baharu.

### Konfigurasi penting
- `JWT_SECRET` (min 32 aksara), `APP_BASE_URL`, `CORS_ORIGINS`, `SESSION_COOKIE_SECURE=true` (HTTPS), `CAPTCHA_SITE_KEY` / `CAPTCHA_SECRET`, `MAIL_HOST` / `MAIL_PORT` / `MAIL_USER` / `MAIL_PASSWORD` / `MAIL_FROM`.
- `app.mail.dev-log=true` mencetak OTP dan pautan ke log — **mesti `false` di production**.
- `app.mfa.enabled=false` untuk matikan MFA semasa pembangunan.

### Had (sebahagian telah diselesaikan dalam v8)
- Captcha tidak dikenakan pada `/api/auth/login`.
- JWT tidak boleh ditarik balik sebelum tamat; tiada refresh token.
- IP direkod daripada `remoteAddr`; di belakang reverse proxy, tetapkan `server.forward-headers-strategy`.
- Tiada "hantar semula emel aktivasi".
- *(Diselesaikan v8: audit beza nilai, had percubaan log masuk.)*

---

## v4 — Halaman awam (portal)

### Ditambah
- Laluan awam tanpa login: `/` (utama), `/katalog`, `/post`, `/post/{slug}`, `/tentang`, `/daftar`, `/lupa-kata-laluan`, `/reset-kata-laluan`.
- Layout awam (`layout/public.html`) dengan navbar, footer dan butang tukar tema.
- Pendaftaran akaun (peranan PENGGUNA automatik) dan aliran lupa/reset kata laluan (token sekali guna, sah 30 minit).
- Katalog gambar dengan tapisan kategori dan paparan besar (modal); senarai dan baca Post dengan pagination.

### Diubah
- Dashboard selepas login dipindah ke `/dashboard` (rekabentuk dashboard tidak berubah).

### Migrasi
- `V3__portal_awam.sql`: jadual `katalog`, `post`, `token_reset`; data contoh; URL menu Dashboard ke `/dashboard`.

### Nota
- Gambar contoh guna picsum.photos (perlu internet).

---

## v3 — PostgreSQL 17, Flyway dan skrin utama portal

### Ditambah
- Pangkalan data **PostgreSQL 17** (`docker-compose.yml`), skema diurus **Flyway** (`ddl-auto=validate`).
  - `V1__skema_asas.sql`: semua jadual dengan lajur audit dan 14 jadual `kod_*`.
  - `V2__data_awal.sql`: peranan, pengguna demo, menu, capaian dan contoh kod (kata laluan di-hash guna `pgcrypto`).
- Sambungan DB melalui env: `DB_URL`, `DB_USER`, `DB_PASSWORD`.
- Skrin utama selepas login bergaya portal: banner ucapan, carian modul, kad modul ikut capaian, kad profil, statistik dan carta (ADMIN).

### Diubah
- H2 dibuang. `config/DataInitializer.java` tidak lagi diperlukan (padam).

### Nota
- `flyway.version` dalam `pom.xml` diset kepada 13.13.0. Jika gagal resolve dari Maven Central, tukar ke 13.12.0 atau buang baris itu.
- Jangan edit migrasi yang telah dijalankan; tambah fail `V{n}__...sql` baharu.

---

## v2 — Modul pentadbiran

### Ditambah
- **Pengguna**, **Peranan**, **Peranan Pengguna**, **Modul**, **Capaian Modul**.
- **Penyelenggaraan Kod** untuk 14 jenis (Agama, Bandar, Bangsa, Bank, Daerah, Etnik, Gelaran, Mukim, Negara, Negeri, Poskod, Status, Warganegara, Zon) — satu controller dan satu set templat.
- Lajur audit pada semua jadual: `id_daftar`, `tarikh_daftar`, `id_kemaskini`, `tarikh_kemaskini` (Spring Data JPA Auditing).
- Menu sidebar **dinamik** mengikut peranan (jadual `modul` + `capaian_modul`).
- Carian dan pagination pada semua senarai; validation dan semakan pendua.
- Log masuk guna No. Pengenalan; peranan daripada jadual Peranan Pengguna.

### Lajur tambahan di luar spesifikasi
- `pengguna.kata_laluan`, `pengguna.aktif` (untuk login); `modul.url`, `modul.ikon` (untuk menu dinamik).

### Had
- Capaian Modul mengawal paparan menu sahaja; akses URL dikawal oleh `SecurityConfig` (`/admin/**` = ADMIN).

---

## v1 — Asas

### Ditambah
- Spring Boot **4.2.0** + Thymeleaf + **AdminLTE 4** (Bootstrap 5) + HTMX.
- Spring Security (log masuk borang), Spring Data JPA (H2), CRUD Users, dashboard dengan carta Chart.js.

### Diperbaiki
- Saiz carta dashboard yang membesar: bekas bersaiz tetap dan `maintainAspectRatio: false`.

---

## Nota operasi (bukan sebahagian patch)

- **`.gitignore`:** abaikan `target/`, IDE, fail rahsia dan data tempatan. Jangan commit `run-local.bat` / `run-local.sh`.
- **`run-local.bat` / `run-local.sh`:** skrip yang menetapkan pembolehubah persekitaran (DB, SMTP, JWT) hanya semasa skrip berjalan, kemudian menjalankan `mvn clean spring-boot:run`. Versi contoh (`*.example.*`) selamat untuk di-commit.
- **Gmail SMTP:** `smtp.gmail.com` port 587, `auth` dan `starttls` diperlukan, dan mesti guna **App Password** 16 aksara (perlu 2-Step Verification). `MAIL_USER` mesti akaun yang menjana App Password itu.
- **Selepas menukar versi lama ke baharu:** jalankan `mvn clean` supaya kelas lama dalam `target/` tidak mencetuskan ralat (cth. entiti `AppUser` lama dari v1).
