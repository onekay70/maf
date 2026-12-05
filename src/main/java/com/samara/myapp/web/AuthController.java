package com.samara.myapp.web;

import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.service.AkaunService;
import com.samara.myapp.service.CaptchaService;
import com.samara.myapp.service.EmelService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
public class AuthController {
    private final AkaunService akaun;
    private final PenggunaRepository penggunaRepo;
    private final CaptchaService captcha;
    private final EmelService emel;

    public AuthController(AkaunService akaun, PenggunaRepository penggunaRepo,
                          CaptchaService captcha, EmelService emel) {
        this.akaun = akaun;
        this.penggunaRepo = penggunaRepo;
        this.captcha = captcha;
        this.emel = emel;
    }

    // ---- Daftar
    @GetMapping("/daftar")
    public String daftar(Model m) {
        m.addAttribute("form", new RegisterForm());
        return "auth/daftar";
    }

    @PostMapping("/daftar")
    public String daftarSubmit(@Valid @ModelAttribute("form") RegisterForm form, BindingResult br,
                               HttpServletRequest req) {
        if (form.getNoPengenalan() != null && penggunaRepo.existsByNoPengenalan(form.getNoPengenalan().trim())) {
            br.rejectValue("noPengenalan", "dup", "No. pengenalan sudah didaftarkan");
        }
        if (!Objects.equals(form.getKataLaluan(), form.getSahkanKataLaluan())) {
            br.rejectValue("sahkanKataLaluan", "match", "Kata laluan tidak sepadan");
        }
        if (!captcha.sahkan(req)) {
            br.reject("captcha", "Pengesahan captcha gagal. Sila cuba lagi.");
        }
        if (br.hasErrors()) return "auth/daftar";
        var info = akaun.daftar(form);
        emel.hantarAktivasi(info.pengguna(), info.token());
        return "redirect:/login?daftar";
    }

    @GetMapping("/aktifkan")
    public String aktifkan(@RequestParam(defaultValue = "") String token) {
        return akaun.aktifkan(token) ? "redirect:/login?aktif" : "redirect:/login?aktiftidaksah";
    }

    /** Pautan pengesahan emel baharu (dihantar ke alamat baharu). */
    @GetMapping("/sahkan-emel")
    public String sahkanEmel(@RequestParam(defaultValue = "") String token,
                             Authentication auth, RedirectAttributes ra) {
        boolean ok = akaun.sahkanEmel(token).isPresent();
        boolean logMasuk = auth != null && auth.isAuthenticated()
                && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);
        if (logMasuk) {
            ra.addFlashAttribute(ok ? "msg" : "err", ok
                    ? "Emel berjaya dikemas kini."
                    : "Pautan pengesahan tidak sah, telah tamat tempoh, atau emel sudah digunakan.");
            return "redirect:/admin/profil";
        }
        return ok ? "redirect:/login?emel" : "redirect:/login?emeltidaksah";
    }

    // ---- Lupa kata laluan
    @GetMapping("/lupa-kata-laluan")
    public String lupa() { return "auth/lupa"; }

    @PostMapping("/lupa-kata-laluan")
    public String lupaSubmit(@RequestParam String id, HttpServletRequest req, RedirectAttributes ra) {
        if (!captcha.sahkan(req)) {
            ra.addFlashAttribute("err", "Pengesahan captcha gagal. Sila cuba lagi.");
            return "redirect:/lupa-kata-laluan";
        }
        akaun.mintaReset(id.trim()).ifPresent(info -> emel.hantarReset(info.pengguna(), info.token()));
        ra.addFlashAttribute("msg",
                "Jika akaun wujud, pautan menetapkan semula kata laluan telah dihantar ke emel. Pautan sah selama 30 minit.");
        return "redirect:/lupa-kata-laluan";
    }

    // ---- Reset kata laluan
    @GetMapping("/reset-kata-laluan")
    public String reset(@RequestParam(defaultValue = "") String token, Model m) {
        ResetForm f = new ResetForm();
        f.setToken(token);
        m.addAttribute("form", f);
        m.addAttribute("valid", akaun.tokenSah(token));
        return "auth/reset";
    }

    @PostMapping("/reset-kata-laluan")
    public String resetSubmit(@Valid @ModelAttribute("form") ResetForm form, BindingResult br, Model m) {
        m.addAttribute("valid", true);
        if (!Objects.equals(form.getKataLaluan(), form.getSahkanKataLaluan())) {
            br.rejectValue("sahkanKataLaluan", "match", "Kata laluan tidak sepadan");
        }
        if (br.hasErrors()) return "auth/reset";
        if (!akaun.resetKataLaluan(form.getToken(), form.getKataLaluan())) {
            m.addAttribute("valid", false);
            return "auth/reset";
        }
        return "redirect:/login?reset";
    }
}
