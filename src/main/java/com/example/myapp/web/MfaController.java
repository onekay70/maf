package com.example.myapp.web;

import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.security.LoginCompletion;
import com.example.myapp.security.MfaSuccessHandler;
import com.example.myapp.service.EmelService;
import com.example.myapp.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@org.springframework.web.bind.annotation.RequestMapping("/login/otp")
public class MfaController {
    private final OtpService otpService;
    private final EmelService emelService;
    private final PenggunaRepository penggunaRepo;
    private final LoginCompletion completion;

    @Value("${app.mfa.otp-minit:5}") private int minit;

    public MfaController(OtpService otpService, EmelService emelService,
                         PenggunaRepository penggunaRepo, LoginCompletion completion) {
        this.otpService = otpService;
        this.emelService = emelService;
        this.penggunaRepo = penggunaRepo;
        this.completion = completion;
    }

    @GetMapping
    public String halaman(HttpSession session, Model m) {
        if (session.getAttribute(MfaSuccessHandler.ATTR_RUJUKAN) == null) return "redirect:/login";
        m.addAttribute("emel", session.getAttribute(MfaSuccessHandler.ATTR_EMEL));
        m.addAttribute("minit", minit);
        return "auth/otp";
    }

    @PostMapping
    public String sahkan(@RequestParam String otp, HttpServletRequest req, HttpServletResponse res,
                         HttpSession session) throws IOException {
        String rujukan = (String) session.getAttribute(MfaSuccessHandler.ATTR_RUJUKAN);
        Authentication auth = (Authentication) session.getAttribute(MfaSuccessHandler.ATTR_AUTH);
        if (rujukan == null || auth == null) return "redirect:/login";

        var hasil = otpService.sahkan(rujukan, otp);
        switch (hasil.status()) {
            case BERJAYA -> {
                bersihkan(session);
                completion.selesai(req, res, auth);
                return null;
            }
            case SALAH -> { return "redirect:/login/otp?salah"; }
            default -> {
                bersihkan(session);
                return "redirect:/login?mfatamat";
            }
        }
    }

    @PostMapping("/hantar-semula")
    public String hantarSemula(HttpSession session, RedirectAttributes ra) {
        String rujukan = (String) session.getAttribute(MfaSuccessHandler.ATTR_RUJUKAN);
        Authentication auth = (Authentication) session.getAttribute(MfaSuccessHandler.ATTR_AUTH);
        if (rujukan == null || auth == null) return "redirect:/login";
        if (!otpService.bolehHantarSemula(rujukan)) {
            return "redirect:/login/otp?tunggu";
        }
        var pengguna = penggunaRepo.findByNoPengenalan(auth.getName()).orElseThrow();
        var baru = otpService.jana(pengguna);
        emelService.hantarOtp(pengguna, baru.kod(), baru.minit());
        session.setAttribute(MfaSuccessHandler.ATTR_RUJUKAN, baru.rujukan());
        return "redirect:/login/otp?dihantar";
    }

    private void bersihkan(HttpSession session) {
        session.removeAttribute(MfaSuccessHandler.ATTR_AUTH);
        session.removeAttribute(MfaSuccessHandler.ATTR_RUJUKAN);
        session.removeAttribute(MfaSuccessHandler.ATTR_EMEL);
    }
}
