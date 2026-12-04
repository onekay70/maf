package com.example.myapp.security;

import com.example.myapp.audit.AuditTrailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Langkah akhir log masuk (selepas kata laluan DAN OTP berjaya). */
@Component
public class LoginCompletion {
    private final HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();
    private final AuditTrailService audit;

    public LoginCompletion(AuditTrailService audit) { this.audit = audit; }

    public void selesai(HttpServletRequest req, HttpServletResponse res, Authentication auth) throws IOException {
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        req.getSession(true);
        req.changeSessionId();
        repo.saveContext(ctx, req, res);
        audit.catatSebagai(auth.getName(), "LOGIN_BERJAYA", null, null, null);
        res.sendRedirect(req.getContextPath() + "/dashboard");
    }
}
