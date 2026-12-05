package com.samara.myapp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Semak konfigurasi sebelum aplikasi bermula dalam profil "prod".
 * Mod: app.prodguard.mode = fail (lalai; aplikasi enggan bermula) atau warn (hanya amaran).
 */
@Component
@Profile("prod")
public class ProdGuard {
    private static final Logger log = LoggerFactory.getLogger(ProdGuard.class);

    public ProdGuard(Environment env) {
        List<String> masalah = new ArrayList<>();

        String site = env.getProperty("app.captcha.site-key", "");
        String secret = env.getProperty("app.captcha.secret", "");
        if (ujian(site) || ujian(secret)) masalah.add("Kunci captcha Turnstile ialah kunci UJIAN. Guna kunci sebenar (app.captcha.site-key / app.captcha.secret).");

        if (env.getProperty("app.mail.dev-log", Boolean.class, false)) masalah.add("app.mail.dev-log=true (OTP dan pautan dicetak dalam log). Matikan.");

        if (!env.getProperty("server.servlet.session.cookie.secure", Boolean.class, false)) masalah.add("server.servlet.session.cookie.secure mesti true (guna HTTPS).");

        String jwt = env.getProperty("app.jwt.secret", "");
        if (jwt.isBlank()) {
            log.warn("ProdGuard: app.jwt.secret tidak dijumpai; pastikan rahsia JWT sebenar ditetapkan (nama sifat mungkin berbeza).");
        } else if (jwt.length() < 32 || jwt.toLowerCase().contains("change") || jwt.toLowerCase().contains("dev")) {
            masalah.add("Rahsia JWT lemah/lalai (minimum 32 aksara dan bukan nilai contoh).");
        }

        if (masalah.isEmpty()) {
            log.info("ProdGuard: konfigurasi production lulus semakan.");
            return;
        }
        String mesej = "ProdGuard: konfigurasi production tidak selamat:\n - " + String.join("\n - ", masalah);
        if ("warn".equalsIgnoreCase(env.getProperty("app.prodguard.mode", "fail"))) {
            log.warn(mesej);
        } else {
            throw new IllegalStateException(mesej);
        }
    }

    private static boolean ujian(String k) {
        return k.startsWith("1x00000000") || k.startsWith("2x00000000") || k.startsWith("3x00000000");
    }
}
