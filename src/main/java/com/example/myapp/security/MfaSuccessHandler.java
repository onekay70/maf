package com.example.myapp.security;

import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.service.EmelService;
import com.example.myapp.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Selepas kata laluan betul: jika MFA aktif, BUANG pengesahan dari sesi, hantar OTP melalui emel,
 * dan simpan Authentication sementara dalam sesi sehingga OTP disahkan (lihat MfaController).
 */
@Component
public class MfaSuccessHandler implements AuthenticationSuccessHandler {
    public static final String ATTR_AUTH = "MFA_AUTH";
    public static final String ATTR_RUJUKAN = "MFA_RUJUKAN";
    public static final String ATTR_EMEL = "MFA_EMEL";

    private final PenggunaRepository penggunaRepo;
    private final OtpService otpService;
    private final EmelService emelService;
    private final LoginCompletion completion;

    @Value("${app.mfa.enabled:true}") private boolean mfaEnabled;

    public MfaSuccessHandler(PenggunaRepository penggunaRepo, OtpService otpService,
                             EmelService emelService, LoginCompletion completion) {
        this.penggunaRepo = penggunaRepo;
        this.otpService = otpService;
        this.emelService = emelService;
        this.completion = completion;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req, HttpServletResponse res, Authentication auth)
            throws IOException {
        if (!mfaEnabled) {
            completion.selesai(req, res, auth);
            return;
        }
        var pengguna = penggunaRepo.findByNoPengenalan(auth.getName()).orElse(null);
        HttpSession session = req.getSession();
        session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        SecurityContextHolder.clearContext();

        if (pengguna == null || pengguna.getEmel() == null || pengguna.getEmel().isBlank()) {
            res.sendRedirect(req.getContextPath() + "/login?mfaerror");
            return;
        }
        var otp = otpService.jana(pengguna);
        emelService.hantarOtp(pengguna, otp.kod(), otp.minit());

        session.setAttribute(ATTR_AUTH, auth);
        session.setAttribute(ATTR_RUJUKAN, otp.rujukan());
        session.setAttribute(ATTR_EMEL, tutup(pengguna.getEmel()));
        res.sendRedirect(req.getContextPath() + "/login/otp");
    }

    private String tutup(String emel) {
        int at = emel.indexOf('@');
        if (at <= 1) return emel;
        return emel.charAt(0) + "***" + emel.substring(at);
    }
}
