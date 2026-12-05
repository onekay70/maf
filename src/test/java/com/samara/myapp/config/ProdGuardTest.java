package com.samara.myapp.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProdGuardTest {

    private MockEnvironment asas() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("app.captcha.site-key", "0x4AAAAAAAkunciSiteSebenar");
        env.setProperty("app.captcha.secret", "0x4BBBBBBBkunciSecretSebenar");
        env.setProperty("app.mail.dev-log", "false");
        env.setProperty("server.servlet.session.cookie.secure", "true");
        env.setProperty("app.jwt.secret", "rahsia-panjang-yang-cukup-untuk-hs256-32aksara");
        return env;
    }

    @Test
    void konfigurasiProductionYangBetulLulus() {
        assertDoesNotThrow(() -> new ProdGuard(asas()));
    }

    @Test
    void kunciCaptchaUjianPadaSiteKeyDitolak() {
        MockEnvironment env = asas();
        env.setProperty("app.captcha.site-key", "1x00000000000000000000AA");
        assertThrows(IllegalStateException.class, () -> new ProdGuard(env));
    }

    @Test
    void kunciCaptchaUjianPadaSecretDitolak() {
        MockEnvironment env = asas();
        env.setProperty("app.captcha.secret", "1x0000000000000000000000000000000AA");
        assertThrows(IllegalStateException.class, () -> new ProdGuard(env));
    }

    @Test
    void devLogHidupDitolak() {
        MockEnvironment env = asas();
        env.setProperty("app.mail.dev-log", "true");
        assertThrows(IllegalStateException.class, () -> new ProdGuard(env));
    }
}
