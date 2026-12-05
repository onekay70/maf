package com.samara.myapp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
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

    /** Status kunci bagi satu akaun. */
    public record Status(int cubaan, LocalDateTime kunciHingga) {
        public int getCubaan() { return cubaan; }
        public LocalDateTime getKunciHingga() { return kunciHingga; }
        /** Dikunci jika masa tamat kunci masih di hadapan. */
        public boolean isTerkunci() {
            return kunciHingga != null && kunciHingga.isAfter(LocalDateTime.now());
        }
    }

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

    /** Buka kunci akaun sekarang. @return true jika memang ada rekod kunci yang dipadam */
    public boolean buka(String username) {
        return jdbc.update("DELETE FROM percubaan_login WHERE username = ?", username) > 0;
    }

    /** Status kunci satu akaun (cubaan 0 jika tiada rekod). */
    public Status status(String username) {
        List<Status> hasil = new ArrayList<>();
        jdbc.query("SELECT cubaan, kunci_hingga FROM percubaan_login WHERE username = ?",
                rs -> {
                    Timestamp k = rs.getTimestamp("kunci_hingga");
                    hasil.add(new Status(rs.getInt("cubaan"), k == null ? null : k.toLocalDateTime()));
                }, username);
        return hasil.isEmpty() ? new Status(0, null) : hasil.get(0);
    }

    /** Status kunci bagi sekumpulan akaun (untuk senarai Kawalan Akaun). */
    public Map<String, Status> statusUntuk(Collection<String> usernames) {
        if (usernames == null || usernames.isEmpty()) return Map.of();
        List<String> senarai = new ArrayList<>(usernames);
        String in = String.join(",", Collections.nCopies(senarai.size(), "?"));
        Map<String, Status> hasil = new HashMap<>();
        jdbc.query("SELECT username, cubaan, kunci_hingga FROM percubaan_login WHERE username IN (" + in + ")",
                rs -> {
                    Timestamp k = rs.getTimestamp("kunci_hingga");
                    hasil.put(rs.getString("username"),
                            new Status(rs.getInt("cubaan"), k == null ? null : k.toLocalDateTime()));
                }, senarai.toArray());
        return hasil;
    }
}
