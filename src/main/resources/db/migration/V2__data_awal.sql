-- V2: data awal (peranan, pengguna demo, modul/menu, capaian, contoh kod)
-- Kata laluan di-hash guna pgcrypto (bcrypt $2a$, serasi dengan BCryptPasswordEncoder Spring).
CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO peranan (kod, keterangan, id_daftar, tarikh_daftar) VALUES
 ('ADMIN',    'Pentadbir Sistem', 'SYSTEM', now()),
 ('PENGGUNA', 'Pengguna Biasa',   'SYSTEM', now());

INSERT INTO pengguna (no_pengenalan, emel, nama, no_telefon, kata_laluan, aktif, id_daftar, tarikh_daftar) VALUES
 ('admin', 'admin@example.com', 'Administrator',  '0123456789', crypt('admin123', gen_salt('bf', 10)), TRUE, 'SYSTEM', now()),
 ('user',  'user@example.com',  'Pengguna Biasa', '0198765432', crypt('user123',  gen_salt('bf', 10)), TRUE, 'SYSTEM', now());

INSERT INTO pengguna_peranan (id_pengguna, id_peranan, id_daftar, tarikh_daftar)
SELECT u.id, r.id, 'SYSTEM', now() FROM pengguna u JOIN peranan r ON
  (u.no_pengenalan = 'admin' AND r.kod = 'ADMIN') OR (u.no_pengenalan = 'user' AND r.kod = 'PENGGUNA');

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar) VALUES
 ('DASHBOARD',   'Laman Utama',          1, NULL, '/', 'bi bi-house-door', 'SYSTEM', now()),
 ('PENTADBIRAN', 'Pentadbiran',          2, NULL, NULL, 'bi bi-gear',      'SYSTEM', now()),
 ('KOD',         'Penyelenggaraan Kod',  3, NULL, NULL, 'bi bi-list-check','SYSTEM', now());

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.susunan, p.id, v.url, v.ikon, 'SYSTEM', now()
FROM (VALUES
 ('PENGGUNA',         'Senarai Pengguna',      1, '/admin/pengguna',         'bi bi-people'),
 ('PERANAN',          'Senarai Peranan',       2, '/admin/peranan',          'bi bi-shield-lock'),
 ('PERANAN_PENGGUNA', 'Peranan Pengguna',      3, '/admin/peranan-pengguna', 'bi bi-person-badge'),
 ('MODUL',            'Senarai Modul',         4, '/admin/modul',            'bi bi-grid'),
 ('CAPAIAN_MODUL',    'Senarai Capaian Modul', 5, '/admin/capaian-modul',    'bi bi-key')
) AS v(kod, ket, susunan, url, ikon)
JOIN modul p ON p.kod = 'PENTADBIRAN';

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.susunan, p.id, v.url, 'bi bi-circle', 'SYSTEM', now()
FROM (VALUES
 ('KOD_AGAMA', 'Agama', 1, '/admin/kod/agama'),
 ('KOD_BANDAR', 'Bandar', 2, '/admin/kod/bandar'),
 ('KOD_BANGSA', 'Bangsa', 3, '/admin/kod/bangsa'),
 ('KOD_BANK', 'Bank', 4, '/admin/kod/bank'),
 ('KOD_DAERAH', 'Daerah', 5, '/admin/kod/daerah'),
 ('KOD_ETNIK', 'Etnik', 6, '/admin/kod/etnik'),
 ('KOD_GELARAN', 'Gelaran', 7, '/admin/kod/gelaran'),
 ('KOD_MUKIM', 'Mukim', 8, '/admin/kod/mukim'),
 ('KOD_NEGARA', 'Negara', 9, '/admin/kod/negara'),
 ('KOD_NEGERI', 'Negeri', 10, '/admin/kod/negeri'),
 ('KOD_POSKOD', 'Poskod', 11, '/admin/kod/poskod'),
 ('KOD_STATUS', 'Status', 12, '/admin/kod/status'),
 ('KOD_WARGANEGARA', 'Warganegara', 13, '/admin/kod/warganegara'),
 ('KOD_ZON', 'Zon', 14, '/admin/kod/zon')
) AS v(kod, ket, susunan, url)
JOIN modul p ON p.kod = 'KOD';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now() FROM modul m CROSS JOIN peranan r WHERE r.kod = 'ADMIN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now() FROM modul m CROSS JOIN peranan r WHERE r.kod = 'PENGGUNA' AND m.kod = 'DASHBOARD';

INSERT INTO kod_agama (kod, keterangan, turutan, flag_aktif, id_daftar, tarikh_daftar) VALUES
 ('ISLAM','Islam',1,TRUE,'SYSTEM', now()), ('BUDDHA','Buddha',2,TRUE,'SYSTEM', now()),
 ('HINDU','Hindu',3,TRUE,'SYSTEM', now()), ('KRISTIAN','Kristian',4,TRUE,'SYSTEM', now());
INSERT INTO kod_negara (kod, keterangan, turutan, flag_aktif, id_daftar, tarikh_daftar) VALUES
 ('MY','Malaysia',1,TRUE,'SYSTEM', now()), ('SG','Singapura',2,TRUE,'SYSTEM', now());
INSERT INTO kod_status (kod, keterangan, turutan, flag_aktif, id_daftar, tarikh_daftar) VALUES
 ('AKTIF','Aktif',1,TRUE,'SYSTEM', now()), ('TAMAT','Tamat',2,TRUE,'SYSTEM', now());
