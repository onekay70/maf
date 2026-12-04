package com.example.myapp.audit;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.stereotype.Component;

@Component
public class AuthEvents {
    private final AuditTrailService audit;

    public AuthEvents(AuditTrailService audit) { this.audit = audit; }

    @EventListener
    public void loginGagal(AbstractAuthenticationFailureEvent e) {
        audit.catatSebagai(String.valueOf(e.getAuthentication().getName()), "LOGIN_GAGAL", null, null,
                e.getException().getClass().getSimpleName());
    }
}
