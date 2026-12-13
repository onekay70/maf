# Panduan putar rahsia

Fail `run-local.sh` pernah dikomit ke repositori ini. Fail itu sudah dipadam, tetapi nilainya masih
boleh dibaca dalam sejarah git. Sesiapa yang ada salinan repositori boleh melihatnya.

## Apa yang terdedah

| Pemboleh ubah | Jenis | Status |
|---|---|---|
| `JWT_SECRET` | Rahsia tandatangan JWT | **Sudah diputar** dalam `run-local.sh` tempatan (tidak dikomit) |
| `DB_PASSWORD` | Kata laluan PostgreSQL | Belum diputar — perlu tindakan anda |
| `MAIL_PASSWORD` | App Password Gmail | Belum diputar — perlu tindakan anda |
| `DB_USER`, `MAIL_USER` | Nama akaun, bukan rahsia | Tidak perlu diputar, tetapi tukar kata laluan akaun itu |

Rahsia yang diputar hanya selamat selepas nilai lama tidak lagi diterima. Putar satu demi satu,
kemudian uji aplikasi.

## 1. Kata laluan pangkalan data

`run-local.sh` menggunakan pengguna `postgres`, iaitu pengguna superuser PostgreSQL tempatan.
Pengguna itu mungkin dikongsi dengan projek lain. Tukar kata laluan hanya selepas anda semak projek lain.

Jana kata laluan baharu:

```bash
openssl rand -base64 24
```

Kemudian tukar dalam PostgreSQL (ganti `<KATA_LALUAN_BAHARU>`):

```sql
ALTER ROLE postgres WITH PASSWORD '<KATA_LALUAN_BAHARU>';
```

Kemas kini `DB_PASSWORD` dalam `run-local.sh` dengan nilai yang sama. Uji:

```bash
./run-local.sh
```

Jika projek lain menggunakan pengguna `postgres`, kemas kini fail rahsia projek itu juga.
Alternatif yang lebih baik: cipta pengguna khusus untuk aplikasi ini, beri hak pada pangkalan data
`myapp` sahaja, dan gunakan pengguna itu dalam `run-local.sh`. Jangan guna superuser untuk aplikasi.

## 2. App Password Gmail

1. Buka akaun Google, kemudian **Security › 2-Step Verification › App passwords**.
2. Padam App Password lama yang pernah dimasukkan ke `run-local.sh`.
3. Cipta App Password baharu (16 aksara).
4. Kemas kini `MAIL_PASSWORD` dalam `run-local.sh`.

Jangan cetak atau kongsi nilai itu.

## 3. JWT

`JWT_SECRET` tempatan sudah diganti dengan nilai rawak 48 bait. Jika anda menggunakan nilai yang sama
di pelayan, jana nilai baharu di sana juga:

```bash
openssl rand -base64 48
```

Selepas nilai baharu dipasang, semua token API lama tidak lagi sah. Pengguna perlu log masuk semula
untuk mendapatkan token baharu. Sesi pelayar biasa tidak terjejas.

## 4. Sejarah git

Rahsia lama masih ada dalam sejarah. Ia tidak boleh dipadam tanpa menulis semula sejarah
(`git filter-repo`) dan memaksa push. Itu mengubah semua commit dan mengganggu pekerja lain.
Selepas semua rahsia diputar, nilai lama tidak berguna, jadi menulis semula sejarah tidak wajib.

Jika anda tetap mahu membersihkan sejarah:
1. Sandarkan repositori.
2. Jalankan `git filter-repo --path run-local.sh --invert-paths`.
3. Beritahu semua pekerja supaya clone semula.
4. Force push hanya selepas semua orang bersetuju.

## 5. Pencegahan

- `run-local.sh` sudah disenaraikan dalam `.gitignore`. Jangan paksa tambah (`git add -f`).
- CI menjalankan gitleaks pada commit baharu dan pada fail semasa. Jika gitleaks mengesan rahsia,
  commit itu gagal.
- Jika gitleaks memberi positif palsu, tambah pengecualian dalam `.gitleaks.toml` — jangan matikan imbasan.
