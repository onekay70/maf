-- V10: hierarki kod (Negeri > Daerah > Mukim, Poskod > Bandar) + data contoh
-- Nota: nombor V10 dipilih untuk mengelak pertembungan dengan migrasi V7-V9 lain yang mungkin sudah wujud.

ALTER TABLE kod_daerah ADD COLUMN id_induk BIGINT REFERENCES kod_negeri (id);
ALTER TABLE kod_mukim  ADD COLUMN id_induk BIGINT REFERENCES kod_daerah (id);
ALTER TABLE kod_bandar ADD COLUMN id_induk BIGINT REFERENCES kod_poskod (id);
CREATE INDEX idx_kod_daerah_induk ON kod_daerah (id_induk);
CREATE INDEX idx_kod_mukim_induk  ON kod_mukim (id_induk);
CREATE INDEX idx_kod_bandar_induk ON kod_bandar (id_induk);

INSERT INTO kod_negeri (kod, keterangan, turutan, flag_aktif, id_daftar, tarikh_daftar) VALUES
 ('SGR','Selangor',1,TRUE,'SYSTEM',now()),
 ('KUL','WP Kuala Lumpur',2,TRUE,'SYSTEM',now()),
 ('JHR','Johor',3,TRUE,'SYSTEM',now());

INSERT INTO kod_daerah (kod, keterangan, turutan, flag_aktif, id_induk, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.t, TRUE, n.id, 'SYSTEM', now()
FROM (VALUES ('PTL','Petaling',1,'SGR'), ('GMB','Gombak',2,'SGR'), ('KLU','Kuala Lumpur',1,'KUL')) AS v(kod, ket, t, negeri)
JOIN kod_negeri n ON n.kod = v.negeri;

INSERT INTO kod_mukim (kod, keterangan, turutan, flag_aktif, id_induk, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.t, TRUE, d.id, 'SYSTEM', now()
FROM (VALUES ('DMS','Damansara',1,'PTL'), ('SBH','Sungai Buloh',2,'PTL'), ('RWG','Rawang',1,'GMB')) AS v(kod, ket, t, daerah)
JOIN kod_daerah d ON d.kod = v.daerah;

INSERT INTO kod_poskod (kod, keterangan, turutan, flag_aktif, id_daftar, tarikh_daftar) VALUES
 ('47000','47000',1,TRUE,'SYSTEM',now()),
 ('48000','48000',2,TRUE,'SYSTEM',now()),
 ('50000','50000',3,TRUE,'SYSTEM',now());

INSERT INTO kod_bandar (kod, keterangan, turutan, flag_aktif, id_induk, id_daftar, tarikh_daftar)
SELECT v.kod, v.ket, v.t, TRUE, p.id, 'SYSTEM', now()
FROM (VALUES ('SBH','Sungai Buloh',1,'47000'), ('RWG','Rawang',2,'48000'), ('KUL','Kuala Lumpur',3,'50000')) AS v(kod, ket, t, poskod)
JOIN kod_poskod p ON p.kod = v.poskod;
