package com.example.myapp.audit;

import com.example.myapp.security.SesiAttr;
import jakarta.servlet.http.HttpSession;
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
 * Tulis ke jejak_audit guna JDBC supaya ia menyertai transaksi JPA yang sama.
 * Dalam mod sokongan (log masuk sebagai), pelaku direkod sebagai PENTADBIR ASAL dan butiran ditanda "[sebagai X]".
 */
@Service
public class AuditTrailService {
    private static final int MAX_BUTIRAN = 4000;
    private final JdbcTemplate jdbc;

    public AuditTrailService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Pelaku sebenar: pentadbir asal jika sedang menyamar, jika tidak pengguna semasa, jika tiada SYSTEM. */
    public static String pelakuSebenar() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            HttpSession ses = s.getRequest().getSession(false);
            if (ses != null && ses.getAttribute(SesiAttr.IMPERSONATOR) instanceof String admin) return admin;
        }
        return semasa();
    }

    private static String semasa() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return "SYSTEM";
        return a.getName();
    }

    private static boolean menyamar() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            HttpSession ses = s.getRequest().getSession(false);
            return ses != null && ses.getAttribute(SesiAttr.IMPERSONATOR) instanceof String;
        }
        return false;
    }

    public void catat(String tindakan, String entiti, String idEntiti, String butiran) {
        String b = butiran;
        if (menyamar()) b = "[sebagai " + semasa() + "]\n" + (butiran == null ? "" : butiran);
        catatSebagai(pelakuSebenar(), tindakan, entiti, idEntiti, b);
    }

    public void catatSebagai(String pengguna, String tindakan, String entiti, String idEntiti, String butiran) {
        String b = butiran == null ? null : (butiran.length() > MAX_BUTIRAN ? butiran.substring(0, MAX_BUTIRAN) : butiran);
        jdbc.update("INSERT INTO jejak_audit (tarikh, pengguna, tindakan, entiti, id_entiti, butiran, alamat_ip) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                Timestamp.valueOf(LocalDateTime.now()), pengguna, tindakan, entiti, idEntiti, b, ip());
    }

    private String ip() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s) {
            return s.getRequest().getRemoteAddr();
        }
        return null;
    }
}
