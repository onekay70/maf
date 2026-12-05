package com.samara.myapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Pembersihan berkala rekod sementara yang sudah tamat supaya jadual tidak membesar tanpa had.
 * Tidak menyentuh jejak_audit atau log_emel (data audit disimpan mengikut dasar operasi).
 */
@Service
public class PembersihanService {
    private static final Logger log = LoggerFactory.getLogger(PembersihanService.class);

    private final JdbcTemplate jdbc;

    @Value("${app.pembersihan.enabled:true}") private boolean enabled;

    public PembersihanService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Scheduled(cron = "${app.pembersihan.cron:0 30 3 * * *}")
    public void jalankan() {
        if (!enabled) return;
        try {
            int otp = jdbc.update("DELETE FROM otp WHERE tamat_tempoh < now() - interval '1 day'");
            int token = jdbc.update("DELETE FROM token_reset WHERE tamat_tempoh < now() - interval '7 days'");
            int kunci = jdbc.update("DELETE FROM percubaan_login "
                    + "WHERE kunci_hingga IS NOT NULL AND kunci_hingga < now() - interval '1 day'");
            log.info("Pembersihan selesai: otp={}, token_reset={}, percubaan_login={}", otp, token, kunci);
        } catch (Exception e) {
            log.warn("Pembersihan gagal: {}", e.getMessage());
        }
    }
}
