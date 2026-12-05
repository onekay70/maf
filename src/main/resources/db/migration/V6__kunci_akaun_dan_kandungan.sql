-- V6: had percubaan log masuk + menu urus Katalog / Post

CREATE TABLE percubaan_login (
    username    VARCHAR(50) PRIMARY KEY,
    cubaan      INTEGER   NOT NULL DEFAULT 0,
    kunci_hingga TIMESTAMP,
    terakhir    TIMESTAMP NOT NULL DEFAULT now()
);

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
VALUES ('KANDUNGAN', 'Kandungan Laman', 4, NULL, NULL, 'bi bi-newspaper', 'SYSTEM', now());

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.susunan, p.id, v.url, v.ikon, 'SYSTEM', now()
FROM (VALUES
 ('KATALOG_ADMIN', 'Urus Katalog', 1, '/admin/katalog', 'bi bi-images'),
 ('POST_ADMIN',    'Urus Post',    2, '/admin/post',    'bi bi-file-earmark-text')
) AS v(kod, ket, susunan, url, ikon)
JOIN modul p ON p.kod = 'KANDUNGAN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod IN ('KANDUNGAN', 'KATALOG_ADMIN', 'POST_ADMIN');
