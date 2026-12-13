-- Tandakan akaun demo yang masih menggunakan kata laluan lalai supaya pengguna
-- dipaksa menukarnya selepas log masuk. Akaun yang kata laluannya sudah ditukar
-- tidak ditanda semula.
ALTER TABLE pengguna ADD COLUMN mesti_tukar_kata_laluan BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE pengguna
SET mesti_tukar_kata_laluan = TRUE
WHERE no_pengenalan = 'admin'
  AND kata_laluan = crypt('admin123', kata_laluan);
