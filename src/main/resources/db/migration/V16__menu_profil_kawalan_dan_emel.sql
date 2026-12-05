-- V16: menu Profil Saya + Kawalan Akaun, token pengesahan emel, dan had panjang emel

-- 1) Selaraskan panjang emel dengan pengesahan borang (150 aksara)
ALTER TABLE pengguna ALTER COLUMN emel TYPE VARCHAR(150);

-- 2) Simpan emel baharu pada token pengesahan (jenis 'EMEL')
ALTER TABLE token_reset ADD COLUMN emel_baharu VARCHAR(150);

-- 3) Menu Profil Saya (semua peranan) dan Kawalan Akaun (ADMIN)
INSERT INTO modul (kod, keterangan, susunan, id_modul, url, ikon, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.susunan, p.id, v.url, v.ikon, 'SYSTEM', now()
FROM (VALUES
 ('PROFIL',        'Profil Saya',   9, '/admin/profil',         'bi bi-person-gear'),
 ('KAWALAN_AKAUN', 'Kawalan Akaun', 10, '/admin/kawalan-akaun', 'bi bi-shield-check')
) AS v(kod, ket, susunan, url, ikon)
JOIN modul p ON p.kod = 'PENTADBIRAN'
ON CONFLICT (kod) DO NOTHING;

-- Profil Saya untuk SEMUA peranan supaya setiap pengguna boleh mengurus akaun sendiri
INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE m.kod = 'PROFIL'
ON CONFLICT (id_modul, id_peranan) DO NOTHING;

-- Kawalan Akaun kekal ADMIN sahaja
INSERT INTO capaian_modul (id_modul, id_peranan, id_daftar, tarikh_daftar)
SELECT m.id, r.id, 'SYSTEM', now()
FROM modul m CROSS JOIN peranan r
WHERE r.kod = 'ADMIN' AND m.kod = 'KAWALAN_AKAUN'
ON CONFLICT (id_modul, id_peranan) DO NOTHING;
