-- V19: Susun semula menu ikut aturan piawai admin.
-- Aturan: perkara harian di atas, kandungan/data di tengah, audit & konfigurasi sistem di bawah.
--   1  Dashboard
--   2  Profil Saya                (semua peranan)
--   10 Pengurusan Pengguna        (pengguna, peranan, peranan pengguna, kawalan akaun)
--   20 Kandungan Laman            (katalog, post)
--   30 Penyelenggaraan Kod        (satu menu, jenis dipilih dalam halaman)
--   40 Komunikasi                 (hantar emel, templat emel, log emel)
--   50 Laporan & Audit            (jejak audit)
--   60 Sistem                     (modul, capaian, tetapan, penjana, sokongan, dokumentasi API)

-- 1) Dashboard: pautan betul ke dashboard admin (sebelum ini '/' = laman awam)
UPDATE modul
SET keterangan = 'Dashboard', url = '/dashboard', susunan = 1, ikon = 'bi bi-speedometer2'
WHERE kod = 'DASHBOARD';

-- 2) Profil Saya sebagai menu aras atas untuk SEMUA peranan (menu ini dibuang dalam V17)
INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
VALUES ('PROFIL', 'Profil Saya', 2, NULL, '/admin/profil', 'bi bi-person-gear', 'SYSTEM', now())
ON CONFLICT (kod) DO UPDATE
SET keterangan = EXCLUDED.keterangan, susunan = EXCLUDED.susunan, id_modul = NULL,
    url = EXCLUDED.url, ikon = EXCLUDED.ikon;

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE m.kod = 'PROFIL'
ON CONFLICT (id_modul, id_peranan) DO NOTHING;

-- 3) Kumpulan menu dan susunannya
UPDATE modul SET keterangan = 'Pengurusan Pengguna', susunan = 10, ikon = 'bi bi-people' WHERE kod = 'PENTADBIRAN';
UPDATE modul SET keterangan = 'Kandungan Laman', susunan = 20, ikon = 'bi bi-newspaper' WHERE kod = 'KANDUNGAN';
UPDATE modul SET keterangan = 'Penyelenggaraan Kod', susunan = 30, ikon = 'bi bi-list-check' WHERE kod = 'KOD';
UPDATE modul SET keterangan = 'Komunikasi', susunan = 40, ikon = 'bi bi-envelope-at' WHERE kod = 'KOMUNIKASI';

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar) VALUES
 ('AUDIT',  'Laporan & Audit', 50, NULL, NULL, 'bi bi-clipboard-data', 'SYSTEM', now()),
 ('SISTEM', 'Sistem',          60, NULL, NULL, 'bi bi-gear-wide-connected', 'SYSTEM', now())
ON CONFLICT (kod) DO UPDATE
SET keterangan = EXCLUDED.keterangan, susunan = EXCLUDED.susunan, ikon = EXCLUDED.ikon, id_modul = NULL;

-- 4) Pengurusan Pengguna
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'PENTADBIRAN'), susunan = 1,
    keterangan = 'Pengguna', ikon = 'bi bi-people' WHERE kod = 'PENGGUNA';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'PENTADBIRAN'), susunan = 2,
    keterangan = 'Peranan', ikon = 'bi bi-shield-lock' WHERE kod = 'PERANAN';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'PENTADBIRAN'), susunan = 3,
    keterangan = 'Peranan Pengguna', ikon = 'bi bi-person-badge' WHERE kod = 'PERANAN_PENGGUNA';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'PENTADBIRAN'), susunan = 4,
    keterangan = 'Kawalan Akaun', ikon = 'bi bi-shield-check' WHERE kod = 'KAWALAN_AKAUN';

-- 5) Kandungan Laman
UPDATE modul SET susunan = 1, keterangan = 'Katalog', ikon = 'bi bi-images' WHERE kod = 'KATALOG_ADMIN';
UPDATE modul SET susunan = 2, keterangan = 'Post', ikon = 'bi bi-file-earmark-text' WHERE kod = 'POST_ADMIN';

-- 6) Komunikasi (log emel dipindah dari Pentadbiran)
UPDATE modul SET susunan = 1, keterangan = 'Hantar Emel', ikon = 'bi bi-send' WHERE kod = 'EMEL_HANTAR';
UPDATE modul SET susunan = 2, keterangan = 'Templat Emel', ikon = 'bi bi-file-earmark-richtext' WHERE kod = 'EMEL_TEMPLAT';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'KOMUNIKASI'), susunan = 3,
    keterangan = 'Log Emel', ikon = 'bi bi-envelope-paper' WHERE kod = 'LOG_EMEL';

-- 7) Laporan & Audit
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'AUDIT'), susunan = 1,
    keterangan = 'Jejak Audit', ikon = 'bi bi-clock-history' WHERE kod = 'JEJAK_AUDIT';

-- 8) Sistem
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 1,
    keterangan = 'Modul', ikon = 'bi bi-grid' WHERE kod = 'MODUL';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 2,
    keterangan = 'Capaian Modul', ikon = 'bi bi-key' WHERE kod = 'CAPAIAN_MODUL';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 3,
    keterangan = 'Tetapan Sistem', ikon = 'bi bi-sliders' WHERE kod = 'TETAPAN';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 4,
    keterangan = 'Penjana CRUD', ikon = 'bi bi-magic' WHERE kod = 'PENJANA';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 5,
    keterangan = 'Sokongan Pengguna', ikon = 'bi bi-headset' WHERE kod = 'SOKONGAN';
UPDATE modul SET id_modul = (SELECT id FROM modul WHERE kod = 'SISTEM'), susunan = 6,
    keterangan = 'Dokumentasi API', ikon = 'bi bi-braces' WHERE kod = 'API_DOCS';

-- 9) Capaian kumpulan baharu untuk ADMIN (kumpulan induk tidak dipaparkan tanpa anak yang dibenarkan)
INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod IN ('AUDIT', 'SISTEM')
ON CONFLICT (id_modul, id_peranan) DO NOTHING;
