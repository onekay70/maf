-- V15: Skrin Profil (nama, emel, telefon), tukar kata laluan, dan buka kunci akaun
-- Tiada jadual baharu. Gunakan kolum sedia ada dalam jadual pengguna.

-- (Pilihan) Tambah indeks untuk carian cepat pada pengguna aktif
CREATE INDEX IF NOT EXISTS idx_pengguna_aktif ON pengguna (aktif);
