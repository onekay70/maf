package com.example.myapp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Had percubaan log masuk. Guna JDBC (jadual percubaan_login) supaya tidak mencetuskan jejak audit entiti.
 * Selepas {@code max-cubaan} kata laluan salah, akaun dikunci {@code kunci-minit} minit.
 */
@Service
public class KunciAkaunService {
    private final JdbcTemplate jdbc;

    @Value("${app.security.max-cubaan:5}") private int maksCubaan;
    @Value("${app.security.kunci-minit:15}") private int kunciMinit;

    public KunciAkaunService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean dikunci(String username) {
        Integer n = jdbc.queryForObject(
                "SELECT count(*) FROM percubaan_login WHERE username = ? AND kunci_hingga > now()",
                Integer.class, username);
        return n != null && n > 0;
    }

    /** @return true jika percubaan ini menyebabkan akaun BARU dikunci */
    public boolean catatGagal(String username) {
        jdbc.update("""
                INSERT INTO percubaan_login (username, cubaan, terakhir) VALUES (?, 1, now())
                ON CONFLICT (username) DO UPDATE SET
                  cubaan = CASE
                      WHEN (percubaan_login.kunci_hingga IS NOT NULL AND percubaan_login.kunci_hingga < now())
                        OR percubaan_login.terakhir < now() - interval '30 minutes' THEN 1
                      ELSE percubaan_login.cubaan + 1 END,
                  kunci_hingga = CASE
                      WHEN percubaan_login.kunci_hingga IS NOT NULL AND percubaan_login.kunci_hingga < now() THEN NULL
                      ELSE percubaan_login.kunci_hingga END,
                  terakhir = now()
                """, username);

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT cubaan, kunci_hingga FROM percubaan_login WHERE username = ?", username);
        if (rows.isEmpty()) return false;
        int cubaan = ((Number) rows.get(0).get("cubaan")).intValue();
        Object kunci = rows.get(0).get("kunci_hingga");
        if (cubaan >= maksCubaan && kunci == null) {
            jdbc.update("UPDATE percubaan_login SET kunci_hingga = now() + (? * interval '1 minute') WHERE username = ?",
                    kunciMinit, username);
            return true;
        }
        return false;
    }

    public void reset(String username) {
        jdbc.update("DELETE FROM percubaan_login WHERE username = ?", username);
    }
}
