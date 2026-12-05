# Naik taraf v4: Halaman awam (portal)

Extract ke atas projek sedia ada (overwrite). Tiada fail perlu dipadam.

## Laluan awam (tanpa login)
/ (utama), /katalog, /post, /post/{slug}, /tentang, /daftar, /lupa-kata-laluan, /reset-kata-laluan, /login

## Perubahan penting
- Dashboard selepas login dipindah ke /dashboard (selepas login terus ke sini).
- Migrasi V3 mengemas kini modul DASHBOARD kepada /dashboard dan mencipta jadual katalog, post, token_reset.
- Reset kata laluan: pautan DILOG ke console (belum ada hantar emel). Cari "PAUTAN RESET KATA LALUAN" dalam log.
  Untuk production, tambah spring-boot-starter-mail dan hantar pautan di AuthController.lupaSubmit.
- Pendaftaran awam memberi peranan PENGGUNA secara automatik.
- Gambar contoh guna picsum.photos (perlu internet). Tukar imej_url dalam jadual katalog/post untuk gambar sebenar.
- Tiada skrin admin untuk urus katalog/post lagi (kandungan dari SQL). Boleh ditambah kemudian.
