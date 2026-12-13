-- Akaun demo "user" juga mesti tukar kata laluan jika masih menggunakan kata laluan lalai.
UPDATE pengguna
SET mesti_tukar_kata_laluan = TRUE
WHERE no_pengenalan = 'user'
  AND kata_laluan = crypt('user123', kata_laluan);
