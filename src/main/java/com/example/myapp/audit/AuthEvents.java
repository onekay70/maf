package com.example.myapp.audit;

import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.security.KunciAkaunService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class AuthEvents {
    private final AuditTrailService audit;
    private final KunciAkaunService kunci;
    private final PenggunaRepository penggunaRepo;

    public AuthEvents(AuditTrailService audit, KunciAkaunService kunci, PenggunaRepository penggunaRepo) {
        this.audit = audit;
        this.kunci = kunci;
        this.penggunaRepo = penggunaRepo;
    }

    @EventListener
    public void loginGagal(AbstractAuthenticationFailureEvent e) {
        String user = String.valueOf(e.getAuthentication().getName());
        audit.catatSebagai(user, "LOGIN_GAGAL", null, null, e.getException().getClass().getSimpleName());

        // Hanya kira kata laluan salah untuk akaun yang wujud (elak jadual membengkak)
        if (e instanceof AuthenticationFailureBadCredentialsEvent && penggunaRepo.existsByNoPengenalan(user)) {
            if (kunci.catatGagal(user)) {
                audit.catatSebagai(user, "AKAUN_DIKUNCI", null, null, "Terlalu banyak percubaan log masuk gagal");
            }
        }
    }

    @EventListener
    public void loginBerjaya(AuthenticationSuccessEvent e) {
        kunci.reset(e.getAuthentication().getName());
    }
}
