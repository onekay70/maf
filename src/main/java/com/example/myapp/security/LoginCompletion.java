package com.example.myapp.security;

import com.example.myapp.audit.AuditTrailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/** Langkah akhir log masuk (selepas kata laluan DAN OTP). Menetapkan peranan aktif. */
@Component
public class LoginCompletion {
    private final PerananSesiService peranan;
    private final AuditTrailService audit;

    public LoginCompletion(PerananSesiService peranan, AuditTrailService audit) {
        this.peranan = peranan;
        this.audit = audit;
    }

    public void selesai(HttpServletRequest req, HttpServletResponse res, Authentication auth) throws IOException {
        List<String> semua = peranan.daripada(auth);
        String aktif = semua.isEmpty() ? null : semua.get(0);

        req.getSession(true);
        req.changeSessionId();
        HttpSession session = req.getSession();
        session.setAttribute(SesiAttr.PERANAN_SEMUA, semua);
        peranan.tetapkan(req, res, peranan.denganPeranan(auth, aktif));

        audit.catatSebagai(auth.getName(), "LOGIN_BERJAYA", null, null, "Peranan aktif: " + aktif);
        res.sendRedirect(req.getContextPath() + (semua.size() > 1 ? "/pilih-peranan" : "/dashboard"));
    }
}
