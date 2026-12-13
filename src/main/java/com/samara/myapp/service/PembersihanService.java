package com.samara.myapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Pembersihan berkala rekod sementara yang sudah tamat supaya jadual tidak membesar tanpa had.
 * Jejak audit hanya dipadam jika {@code app.audit.simpan-hari} lebih besar daripada 0.
 * Log emel tidak disentuh.
 */
@Service
public class PembersihanService {
    private static final Logger log = LoggerFactory.getLogger(PembersihanService.class);

    private final JdbcTemplate jdbc;

    @Value("${app.pembersihan.enabled:true}") private boolean enabled;
    @Value("${app.audit.simpan-hari:0}") private int simpanHari;

    public PembersihanService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Scheduled(cron = "${app.pembersihan.cron:0 30 3 * * *}")
    public void jalankan() {
        if (!enabled) return;
        try {
            int otp = jdbc.update("DELETE FROM otp WHERE tamat_tempoh < now() - interval '1 day'");
            int token = jdbc.update("DELETE FROM token_reset WHERE tamat_tempoh < now() - interval '7 days'");
            int kunci = jdbc.update("DELETE FROM percubaan_login "
                    + "WHERE kunci_hingga IS NOT NULL AND kunci_hingga < now() - interval '1 day'");
            int audit = 0;
            if (simpanHari > 0) {
                audit = jdbc.update("DELETE FROM jejak_audit "
                        + "WHERE tarikh < now() - (? * interval '1 day')", simpanHari);
            }
            log.info("Pembersihan selesai: otp={}, token_reset={}, percubaan_login={}, jejak_audit={}",
                    otp, token, kunci, audit);
        } catch (Exception e) {
            log.warn("Pembersihan gagal: {}", e.getMessage());
        }
    }
}
