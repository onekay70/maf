package com.samara.myapp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Semakan akaun demo dalam profil "prod": aplikasi enggan bermula jika akaun
 * "admin" masih menggunakan {@code admin123} atau "user" masih menggunakan {@code user123}.
 *
 * <p>Semakan berjalan semasa konteks Spring dibina, selepas Flyway dan SEBELUM pelayan web
 * membuka port. Jadi tiada tempoh aplikasi boleh diakses dengan kata laluan lalai.
 * Mod {@code app.prodguard.mode=warn} hanya mencatat amaran, sama seperti {@link ProdGuard}.
 */
@Component
@Profile("prod")
@DependsOn("flywayInitializer")
public class ProdAkaunGuard implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(ProdAkaunGuard.class);

    static final String SQL_DEMO =
            "select no_pengenalan, kata_laluan from pengguna where no_pengenalan in ('admin', 'user')";

    static final Map<String, String> KATA_LALUAN_LALAI;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("admin", "admin123");
        m.put("user", "user123");
        KATA_LALUAN_LALAI = Collections.unmodifiableMap(m);
    }

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final Environment env;

    public ProdAkaunGuard(JdbcTemplate jdbc, PasswordEncoder encoder, Environment env) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.env = env;
    }

    @Override
    public void afterPropertiesSet() {
        semak();
    }

    void semak() {
        List<Map<String, Object>> baris;
        try {
            baris = jdbc.queryForList(SQL_DEMO);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Semakan akaun demo gagal: " + e.getMessage(), e);
        }

        List<String> lalai = new ArrayList<>();
        for (Map<String, Object> barisPengguna : baris) {
            String nama = String.valueOf(barisPengguna.get("no_pengenalan"));
            String hash = String.valueOf(barisPengguna.get("kata_laluan"));
            String kataLaluan = KATA_LALUAN_LALAI.get(nama);
            if (kataLaluan != null && encoder.matches(kataLaluan, hash)) lalai.add(nama);
        }

        if (lalai.isEmpty()) {
            log.info("ProdAkaunGuard: akaun demo tidak menggunakan kata laluan lalai.");
            return;
        }

        String mesej = "ProdAkaunGuard: akaun demo masih menggunakan kata laluan lalai: "
                + String.join(", ", lalai) + ". "
                + "Tukar kata laluan akaun itu, atau padam akaun demo, sebelum menjalankan production. "
                + "Langkah pembetulan ada dalam README (Akaun demo di production).";
        if ("warn".equalsIgnoreCase(env.getProperty("app.prodguard.mode", "fail"))) {
            log.warn(mesej);
        } else {
            throw new IllegalStateException(mesej);
        }
    }
}
