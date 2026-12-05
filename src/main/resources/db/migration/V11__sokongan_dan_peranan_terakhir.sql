-- V11: peranan aktif terakhir per pengguna + menu Sokongan Pengguna

CREATE TABLE pilihan_pengguna (
    username         VARCHAR(50) PRIMARY KEY,
    peranan_terakhir VARCHAR(50) NOT NULL,
    dikemas          TIMESTAMP   NOT NULL DEFAULT now()
);

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT 'SOKONGAN', 'Sokongan Pengguna', 9, p.id, '/admin/sokongan', 'bi bi-headset', 'SYSTEM', now()
FROM modul p WHERE p.kod = 'PENTADBIRAN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod = 'SOKONGAN';
