-- V13: menu Penjana CRUD (di bawah Pentadbiran)
INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT 'PENJANA', 'Penjana CRUD', 10, p.id, '/admin/penjana', 'bi bi-magic', 'SYSTEM', now()
FROM modul p WHERE p.kod = 'PENTADBIRAN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod = 'PENJANA';
