-- V14: Tetapan sistem (suis fungsi berisiko melalui DB; pintu keselamatan lain di application-prod.yml)
CREATE TABLE tetapan_sistem (
    kod        VARCHAR(50)  PRIMARY KEY,
    nilai      VARCHAR(10)  NOT NULL,
    id_kemaskini     VARCHAR(50),
    tarikh_kemaskini TIMESTAMP
);

-- Nilai awal YA supaya pembangunan tidak terjejas. Di production, penjana dan Swagger dikunci mati oleh
-- application-prod.yml (app.fitur.paksa-mati) walaupun nilai DB ialah YA.
INSERT INTO tetapan_sistem (kod, nilai) VALUES
('PENJANA_AKTIF', 'YA'),
('SWAGGER_AKTIF', 'YA'),
('SOKONGAN_AKTIF', 'YA');

INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT 'TETAPAN', 'Tetapan Sistem', 11, p.id, '/admin/tetapan', 'bi bi-gear', 'SYSTEM', now()
FROM modul p WHERE p.kod = 'PENTADBIRAN';

INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod = 'TETAPAN';
