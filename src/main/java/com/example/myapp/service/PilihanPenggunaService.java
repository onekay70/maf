package com.example.myapp.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Simpan peranan aktif terakhir setiap pengguna (JDBC, jadual pilihan_pengguna) supaya log masuk seterusnya terus menggunakannya. */
@Service
public class PilihanPenggunaService {
    private final JdbcTemplate jdbc;

    public PilihanPenggunaService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<String> terakhir(String username) {
        return jdbc.queryForList("SELECT peranan_terakhir FROM pilihan_pengguna WHERE username = ?",
                String.class, username).stream().findFirst();
    }

    public void simpan(String username, String kod) {
        jdbc.update("""
                INSERT INTO pilihan_pengguna (username, peranan_terakhir, dikemas) VALUES (?, ?, now())
                ON CONFLICT (username) DO UPDATE SET peranan_terakhir = EXCLUDED.peranan_terakhir, dikemas = now()
                """, username, kod);
    }
}
