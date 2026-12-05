package com.example.myapp.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Tulis ke jejak_audit guna JDBC supaya ia menyertai transaksi JPA yang sama
 * (rollback entiti = rollback audit) dan tidak mencetuskan Hibernate flush.
 */
@Service
public class AuditTrailService {
    private static final int MAX_BUTIRAN = 4000;
    private final JdbcTemplate jdbc;

    public AuditTrailService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void catat(String tindakan, String entiti, String idEntiti, String butiran) {
        catatSebagai(semasa(), tindakan, entiti, idEntiti, butiran);
    }

    public void catatSebagai(String pengguna, String tindakan, String entiti, String idEntiti, String butiran) {
        String b = butiran == null ? null : (butiran.length() > MAX_BUTIRAN ? butiran.substring(0, MAX_BUTIRAN) : butiran);
        jdbc.update("INSERT INTO jejak_audit (tarikh, pengguna, tindakan, entiti, id_entiti, butiran, alamat_ip) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                Timestamp.valueOf(LocalDateTime.now()), pengguna, tindakan, entiti, idEntiti, b, ip());
    }

    private String semasa() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return "SYSTEM";
        return a.getName();
    }

    private String ip() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            return s.getRequest().getRemoteAddr();
        }
        return null;
    }
}
