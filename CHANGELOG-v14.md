## v14 — Skrin Profil + tukar kata laluan + kawalan akaun

> Tampal seksyen ini di bahagian atas `CHANGELOG.md`.

### Ditambah
- **Profil Saya** (`/admin/profil`): sunting nama, emel dan telefon sendiri; tukar kata laluan sendiri (semak kata laluan semasa, sahkan padan, mesti berbeza daripada semasa). Direkod dalam Jejak Audit (`UBAH_PROFIL`, `TUKAR_KATA_LALUAN`).
- **Kawalan Akaun** (`/admin/kawalan-akaun`): senarai pengguna dengan status, percubaan gagal dan masa dikunci; butang buka kunci, nyahaktif dan aktifkan. Hanya ADMIN. Direkod dalam Jejak Audit (`BUKA_KUNCI`, `NYAHAKTIF_AKAUN`, `AKTIFKAN_AKAUN`).
- Migrasi `V15__profil_dan_kawalan_akaun.sql` (indeks tambahan pada pengguna aktif).

### Nota
- Tukar kata laluan tidak memaksa log keluar sesi lain (belum dilaksanakan).
- Nyahaktif akaun tidak memutuskan sesi yang sedang hidup (perlu log keluar).
