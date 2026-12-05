# Panduan hardening (v13)

## 1. Menjalankan dalam production
```
SPRING_PROFILES_ACTIVE=prod
```
Aplikasi **enggan bermula** (ProdGuard) jika: kunci captcha ialah kunci ujian, `app.mail.dev-log=true`,
cookie sesi tidak `secure`, atau rahsia JWT lemah. Untuk mod amaran sahaja (sementara): `APP_PRODGUARD_MODE=warn`.

Pemboleh ubah persekitaran biasa:
| Tujuan | Pemboleh ubah |
|---|---|
| Kunci captcha | `APP_CAPTCHA_SITE_KEY`, `APP_CAPTCHA_SECRET_KEY` |
| Rahsia JWT | `JWT_SECRET` (atau nama sifat yang anda guna) |
| Buka penjana di prod (sementara) | `APP_FITUR_PAKSA_MATI=swagger` lalu mulakan semula, kemudian hidupkan suis di Tetapan Sistem |
| Buka Swagger di prod | `APP_FITUR_PAKSA_MATI=penjana`, `SPRINGDOC_API_DOCS_ENABLED=true`, `SPRINGDOC_SWAGGER_UI_ENABLED=true` |
| Mod CSP | `APP_SECURITY_CSP_MODE=report-only|enforce|off` |

## 2. Cara fungsi dikawal
Fungsi **aktif** = tidak dikunci `app.fitur.paksa-mati` **DAN** suis DB = YA (menu *Pentadbiran › Tetapan Sistem*).
- Dev: tiada kunci, suis YA sejak migrasi.
- Prod: penjana dan Swagger dikunci mati; Sokongan Pengguna boleh dihidup/matikan melalui suis.
- Perubahan suis berkuat kuasa dalam 30 saat.
- Skrin Sokongan: URL dipadankan melalui `app.fitur.sokongan-laluan` (lalai `/sokongan,/admin/sokongan`).
  **Semak URL sebenar skrin sokongan anda** dan laraskan sifat ini jika berbeza.

## 3. Header keselamatan
Tambahan: `Referrer-Policy`, `Permissions-Policy`, `Cross-Origin-Opener-Policy`, dan CSP.
CSP lalai ialah **report-only** (tidak memecahkan halaman). Langkah mengikatnya:
1. Buka aplikasi dengan DevTools (Console) terbuka dan layari semua skrin.
2. Jika ada mesej "violates the following Content Security Policy directive", tambah sumber itu
   (CDN lain) pada `app.security.csp-cdn` (dipisahkan ruang).
3. Apabila bersih, tetapkan `app.security.csp-mode=enforce`.
Nota: dasar ini membenarkan `'unsafe-inline'` (kerana skrip dalam halaman). Pengetatan lanjut (nonce) memerlukan perubahan templat.

## 4. Had kadar
POST ke `/login`, `/daftar`, `/lupa-kata-laluan`, `/reset-kata-laluan`, `/aktifkan`, `/api/auth` dihadkan
(lalai 30 permintaan seminit setiap IP setiap laluan; respons 429). Dalam memori, setiap instans.
Di belakang proxy, hidupkan `server.forward-headers-strategy=framework`, jika tidak semua pengguna dianggap satu IP.

## 5. SRI dan penguncian versi CDN (LANGKAH MANUAL)
Cari semua `<script src="https://cdn...">` dan `<link href="https://cdn...">` dalam `templates/layout/*.html`.
1. Tukar tag terapung (cth. `@4`) kepada **versi tepat** yang anda gunakan sekarang.
2. Kira hash (PowerShell):
```
$r = Invoke-WebRequest -UseBasicParsing "URL_FAIL"; $h = [System.Security.Cryptography.SHA384]::Create().ComputeHash($r.RawContentStream.ToArray()); "sha384-" + [Convert]::ToBase64String($h)
```
3. Tambah atribut: `integrity="sha384-..." crossorigin="anonymous"`.
Alternatif: muat turun fail dan hos sendiri di `static/vendor/` (tiada kebergantungan luar).
