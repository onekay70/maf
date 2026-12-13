package com.samara.myapp.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdAkaunGuardTest {

    private static final String HASH = "$2a$10$hash";

    @Mock JdbcTemplate jdbc;
    @Mock PasswordEncoder encoder;

    private ProdAkaunGuard guard(MockEnvironment env) {
        return new ProdAkaunGuard(jdbc, encoder, env);
    }

    private MockEnvironment env() {
        return new MockEnvironment();
    }

    private Map<String, Object> baris(String nama, String hash) {
        return Map.of("no_pengenalan", nama, "kata_laluan", hash);
    }

    @Test
    void kataLaluanLalaiAdminMenghalangAplikasiBermula() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(baris("admin", HASH)));
        when(encoder.matches("admin123", HASH)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> guard(env()).run(null));
    }

    @Test
    void kataLaluanLalaiUserJugaMenghalangAplikasiBermula() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(baris("user", HASH)));
        when(encoder.matches("user123", HASH)).thenReturn(true);

        var ex = assertThrows(IllegalStateException.class, () -> guard(env()).run(null));

        assertTrue(ex.getMessage().contains("user"), "mesej mesti menyebut akaun user");
    }

    @Test
    void duaDuaKataLaluanSudahDitukarLulus() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(baris("admin", HASH), baris("user", HASH)));
        when(encoder.matches("admin123", HASH)).thenReturn(false);
        when(encoder.matches("user123", HASH)).thenReturn(false);

        assertDoesNotThrow(() -> guard(env()).run(null));
    }

    @Test
    void akaunDemoTiadaLulus() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of());

        assertDoesNotThrow(() -> guard(env()).run(null));
    }

    @Test
    void modWarnHanyaMencatatAmaran() {
        MockEnvironment env = env();
        env.setProperty("app.prodguard.mode", "warn");
        when(jdbc.queryForList(anyString())).thenReturn(List.of(baris("admin", HASH)));
        when(encoder.matches("admin123", HASH)).thenReturn(true);

        assertDoesNotThrow(() -> guard(env).run(null));
    }
}
