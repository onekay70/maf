package com.example.myapp.security;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.service.ActiveRoleService;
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

/** Langkah akhir log masuk (selepas kata laluan DAN OTP berjaya). */
@Component
public class LoginCompletion {
    private final HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();
    private final AuditTrailService audit;
    private final ActiveRoleService activeRole;

    public LoginCompletion(AuditTrailService audit, ActiveRoleService activeRole) {
        this.audit = audit;
        this.activeRole = activeRole;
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
        if (session != null) {
            session.removeAttribute(ActiveRoleService.ATTR);
            if (roles.size() == 1) session.setAttribute(ActiveRoleService.ATTR, roles.get(0));
        }
        audit.catatSebagai(auth.getName(), "LOGIN_BERJAYA", null, null, null);
        // Berbilang peranan: pengguna mesti memilih peranan aktif dahulu
        res.sendRedirect(req.getContextPath() + (roles.size() > 1 ? "/pilih-peranan" : "/dashboard"));
    }
}
