## v10 — Pilih berbilang peranan (checkbox), peranan terakhir, sokongan pengguna

> Tampal seksyen ini di bahagian atas `CHANGELOG.md`.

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
