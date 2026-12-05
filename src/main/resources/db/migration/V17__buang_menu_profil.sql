-- V17: Profil Saya kini dipaparkan sebagai modal (bukan menu), jadi buang menu PROFIL.
-- Akses /admin/profil dan /admin/profil/modal dibenarkan untuk semua peranan aktif dalam SecurityConfig.

DELETE FROM capaian_modul
WHERE id_modul IN (SELECT id FROM modul WHERE kod = 'PROFIL');

DELETE FROM modul WHERE kod = 'PROFIL';
