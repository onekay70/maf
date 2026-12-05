-- V18: Penyelenggaraan Kod dipaparkan sebagai SATU menu.
-- Senarai jenis kod (Agama, Bandar, ...) kini dipilih dalam halaman melalui nav kiri,
-- jadi sub-menu per jenis tidak diperlukan lagi dalam sidebar.

-- Buang capaian bagi sub-menu jenis kod (KOD_AGAMA, KOD_BANDAR, ...)
DELETE FROM capaian_modul
WHERE id_modul IN (
    SELECT id FROM modul WHERE id_modul = (SELECT id FROM modul WHERE kod = 'KOD')
);

-- Buang sub-menu jenis kod
DELETE FROM modul
WHERE id_modul = (SELECT id FROM modul WHERE kod = 'KOD');

-- Menu induk menuju ke /admin/kod (dihalakan ke jenis pertama oleh KodIndexController)
UPDATE modul SET url = '/admin/kod' WHERE kod = 'KOD';
