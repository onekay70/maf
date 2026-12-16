# Panduan backup dan restore

Dokumen ini menerangkan cara menyandarkan pangkalan data, fail muat naik dan
rahsia, kemudian menguji pemulihannya. Uji restore sekurang-kurangnya sekali sebulan.

## 1. Apa yang perlu disandarkan

| Bahan | Lokasi | Keterangan |
|---|---|---|
| Pangkalan data | PostgreSQL, DB `myapp` | Semua data aplikasi |
| Fail muat naik | `app.upload-dir` (lalai `./uploads`) | Gambar yang dimuat naik pengguna |
| Rahsia | Pemboleh ubah persekitaran / `run-local.sh` | Jangan simpan dalam repositori git |

Sandaran pangkalan data sahaja tidak cukup. Fail muat naik dan rahsia mesti disimpan
di lokasi berasingan yang selamat.

## 2. Sandaran pangkalan data

Guna format `custom` (`-Fc`). Format ini mampat dan membolehkan restore separa.

```bash
STAMP=$(date +%Y%m%d-%H%M)
pg_dump -h 127.0.0.1 -U myapp -d myapp -Fc -f "myapp-$STAMP.dump"
```

Semak fail sandaran boleh dibaca:

```bash
pg_restore --list "myapp-$STAMP.dump" | head -20
```

Sandaran automatik harian dengan `cron` (contoh, 02:00):

```cron
0 2 * * * pg_dump -h 127.0.0.1 -U myapp -d myapp -Fc -f /var/backups/myapp-$(date +\%F).dump
```

Gunakan fail `~/.pgpass` atau `PGPASSWORD` daripada fail terlindung. Jangan letak
kata laluan terus dalam baris `cron` atau skrip yang dikomit.

## 3. Sandaran fail muat naik

```bash
tar -czf "uploads-$STAMP.tar.gz" uploads/
```

## 4. Restore ke pangkalan data baharu

Sentiasa uji restore ke pangkalan data berasingan dahulu. Jangan tulis ganti
pangkalan data production semasa aplikasi masih berjalan.

```bash
createdb -h 127.0.0.1 -U myapp myapp_restore
pg_restore -h 127.0.0.1 -U myapp -d myapp_restore --clean --if-exists "myapp-$STAMP.dump"
```

Semak data:

```bash
psql -h 127.0.0.1 -U myapp -d myapp_restore -c "select count(*) from pengguna;"
psql -h 127.0.0.1 -U myapp -d myapp_restore -c \
  "select version, description, success from flyway_schema_history order by installed_rank desc limit 5;"
```

Semua baris `flyway_schema_history` mesti `success = t`. Kemudian mulakan aplikasi
dengan `DB_URL` yang menunjuk ke `myapp_restore`. Aplikasi mesti bermula tanpa
perubahan skema kerana `ddl-auto=validate`.

Selepas semakan lulus, tukar nama pangkalan data jika perlu:

```bash
psql -h 127.0.0.1 -U myapp -d postgres -c "ALTER DATABASE myapp RENAME TO myapp_lama;"
psql -h 127.0.0.1 -U myapp -d postgres -c "ALTER DATABASE myapp_restore RENAME TO myapp;"
```

## 5. Dasar penyimpanan sandaran

- Simpan 7 sandaran harian, 4 sandaran mingguan dan 12 sandaran bulanan.
- Simpan satu salinan di luar pelayan (mesin lain atau storan awan).
- Sulitkan sandaran. Ia mengandungi data pengguna dan hash kata laluan.
- Uji restore setiap bulan. Rekod tarikh dan keputusan ujian.
- CI menjalankan semakan restore ini pada setiap push (kerja `pulih` dalam `.github/workflows/build.yml`).
- Padam sandaran lama mengikut jadual. Jangan simpan tanpa had.
- Jangan simpan sandaran dalam repositori git.

## 6. Bila perlu backup segera

Sebelum:

- migrasi Flyway yang mengubah atau memadam data,
- naik taraf versi aplikasi,
- perubahan besar pada peranan atau capaian modul.

Selepas restore, uji log masuk, satu halaman senarai dan satu operasi simpan.
