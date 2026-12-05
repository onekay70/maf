package com.example.myapp.web;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.security.PerananSesiService;
import com.example.myapp.security.SesiAttr;
import com.example.myapp.service.PenggunaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Log masuk sebagai pengguna lain untuk sokongan. Semua tindakan direkod atas nama pentadbir asal. */
@Controller
public class SokonganController {
    private final PenggunaService penggunaService;
    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;
    private final UserDetailsService userDetailsService;
    private final PerananSesiService peranan;
    private final AuditTrailService audit;

    public SokonganController(PenggunaService penggunaService, PenggunaRepository penggunaRepo,
                              PenggunaPerananRepository ppRepo, UserDetailsService userDetailsService,
                              PerananSesiService peranan, AuditTrailService audit) {
        this.penggunaService = penggunaService;
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
        this.userDetailsService = userDetailsService;
        this.peranan = peranan;
        this.audit = audit;
    }

    private boolean admin(Authentication a) {
        return a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping("/admin/sokongan")
    public String senarai(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Model m) {
        m.addAttribute("page", penggunaService.search(q, PageUtil.of(page)));
        m.addAttribute("q", q);
        m.addAttribute("base", "/admin/sokongan");
        return "sokongan/list";
    }

    @PostMapping("/admin/sokongan/{id}/mula")
    public String mula(@PathVariable Long id, Authentication auth, HttpSession session,
                       HttpServletRequest req, HttpServletResponse res, RedirectAttributes ra) {
        if (!admin(auth)) {
            ra.addFlashAttribute("err", "Hanya pentadbir (peranan ADMIN) boleh menggunakan ciri ini.");
            return "redirect:/admin/sokongan";
        }
        if (session.getAttribute(SesiAttr.IMPERSONATOR) != null) {
            ra.addFlashAttribute("err", "Anda sudah dalam mod sokongan. Kembali ke akaun anda dahulu.");
            return "redirect:/admin/sokongan";
        }
        Pengguna sasaran = penggunaRepo.findById(id).orElse(null);
        if (sasaran == null) {
            ra.addFlashAttribute("err", "Pengguna tidak wujud.");
            return "redirect:/admin/sokongan";
        }
        if (sasaran.getNoPengenalan().equals(auth.getName())) {
            ra.addFlashAttribute("err", "Tidak boleh log masuk sebagai diri sendiri.");
            return "redirect:/admin/sokongan";
        }
        if (!sasaran.isAktif()) {
            ra.addFlashAttribute("err", "Akaun sasaran tidak aktif.");
            return "redirect:/admin/sokongan";
        }
        List<String> roles = ppRepo.findByPenggunaId(sasaran.getId()).stream()
                .map(pp -> pp.getPeranan().getKod()).sorted().toList();
        if (roles.contains("ADMIN")) {
            ra.addFlashAttribute("err", "Tidak boleh log masuk sebagai pentadbir lain.");
            return "redirect:/admin/sokongan";
        }

        UserDetails ud = userDetailsService.loadUserByUsername(sasaran.getNoPengenalan());
        var aktif = roles.isEmpty() ? List.<SimpleGrantedAuthority>of() : List.of(new SimpleGrantedAuthority("ROLE_" + roles.get(0)));
        Authentication baru = UsernamePasswordAuthenticationToken.authenticated(ud, null, aktif);

        audit.catatSebagai(auth.getName(), "IMPERSONATE_MULAI", "Pengguna", String.valueOf(id),
                "Log masuk sebagai " + sasaran.getNoPengenalan());

        session.setAttribute(SesiAttr.IMPERSONATOR, auth.getName());
        session.setAttribute(SesiAttr.IMPERSONATOR_AUTH, auth);
        session.setAttribute(SesiAttr.IMPERSONATOR_SEMUA, session.getAttribute(SesiAttr.PERANAN_SEMUA));
        session.setAttribute(SesiAttr.PERANAN_SEMUA, roles);
        peranan.tetapkan(req, res, baru);
        return "redirect:/dashboard";
    }

    @PostMapping("/sokongan/berhenti")
    public String berhenti(Authentication auth, HttpSession session, HttpServletRequest req,
                           HttpServletResponse res, RedirectAttributes ra) {
        Object admin = session.getAttribute(SesiAttr.IMPERSONATOR);
        Object asal = session.getAttribute(SesiAttr.IMPERSONATOR_AUTH);
        if (!(admin instanceof String adminNama) || !(asal instanceof Authentication asalAuth)) {
            return "redirect:/dashboard";
        }
        audit.catatSebagai(adminNama, "IMPERSONATE_TAMAT", "Pengguna", null, "Tamat sebagai " + auth.getName());
        session.setAttribute(SesiAttr.PERANAN_SEMUA, session.getAttribute(SesiAttr.IMPERSONATOR_SEMUA));
        session.removeAttribute(SesiAttr.IMPERSONATOR);
        session.removeAttribute(SesiAttr.IMPERSONATOR_AUTH);
        session.removeAttribute(SesiAttr.IMPERSONATOR_SEMUA);
        peranan.tetapkan(req, res, asalAuth);
        ra.addFlashAttribute("msg", "Anda kembali ke akaun " + adminNama + ".");
        return "redirect:/admin/sokongan";
    }
}
