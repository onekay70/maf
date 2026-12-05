package com.example.myapp.security;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.service.ActiveRoleService;
import com.example.myapp.service.PilihanPenggunaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/** Langkah akhir log masuk (selepas kata laluan DAN OTP berjaya). */
@Component
public class LoginCompletion {
    private final HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();
    private final AuditTrailService audit;
    private final ActiveRoleService activeRole;
    private final PilihanPenggunaService pilihan;

    public LoginCompletion(AuditTrailService audit, ActiveRoleService activeRole, PilihanPenggunaService pilihan) {
        this.audit = audit;
        this.activeRole = activeRole;
        this.pilihan = pilihan;
    }

    public void selesai(HttpServletRequest req, HttpServletResponse res, Authentication auth) throws IOException {
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        req.getSession(true);
        req.changeSessionId();
        repo.saveContext(ctx, req, res);

        List<String> roles = activeRole.roles(auth);
        HttpSession session = req.getSession(false);
        String sasaran = "/dashboard";
        if (session != null) {
            session.removeAttribute(ActiveRoleService.ATTR);
            if (roles.size() == 1) {
                session.setAttribute(ActiveRoleService.ATTR, roles.get(0));
            } else if (roles.size() > 1) {
                // Guna peranan aktif TERAKHIR jika masih sah; jika tiada, pengguna diminta memilih
                Optional<String> terakhir = pilihan.terakhir(auth.getName()).filter(roles::contains);
                if (terakhir.isPresent()) session.setAttribute(ActiveRoleService.ATTR, terakhir.get());
                else sasaran = "/pilih-peranan";
            }
        }
        audit.catatSebagai(auth.getName(), "LOGIN_BERJAYA", null, null, null);
        res.sendRedirect(req.getContextPath() + sasaran);
    }
}
