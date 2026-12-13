package com.samara.myapp.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Dasar simpanan jejak audit: padam hanya apabila simpan-hari > 0. */
class PembersihanServiceTest {

    private PembersihanService servis(JdbcTemplate jdbc, boolean enabled, int simpanHari) {
        PembersihanService s = new PembersihanService(jdbc);
        ReflectionTestUtils.setField(s, "enabled", enabled);
        ReflectionTestUtils.setField(s, "simpanHari", simpanHari);
        return s;
    }

    @Test
    void dimatikanTidakMenyentuhPangkalanData() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        servis(jdbc, false, 365).jalankan();
        verifyNoInteractions(jdbc);
    }

    @Test
    void simpanHariSifarMenjagaJejakAudit() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        servis(jdbc, true, 0).jalankan();

        verify(jdbc, never()).update(contains("jejak_audit"), anyInt());
        verify(jdbc).update(contains("otp"));
    }

    @Test
    void simpanHariPositifMemadamJejakAuditLama() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(anyString(), anyInt())).thenReturn(7);
        servis(jdbc, true, 30).jalankan();

        verify(jdbc).update(contains("jejak_audit"), eq(30));
    }
}
