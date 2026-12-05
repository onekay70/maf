package com.example.myapp.web;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.security.SokonganSession;
import com.example.myapp.service.ActiveRoleService;
import com.example.myapp.service.AppUserDetailsService;
import com.example.myapp.service.PilihanPenggunaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Sokongan pengguna: pentadbir (peranan aktif ADMIN) log masuk sebagai pengguna lain (bukan ADMIN)
 * untuk membantu. Semua tindakan direkod atas nama pentadbir (lihat audit.Pelaku).
 */
@Controller
public class SokonganController {
    private static final String BASE = "/admin/sokongan";

    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;
    private final AppUserDetailsService userDetails;
    private final ActiveRoleService activeRole;
    private final PilihanPenggunaService pilihan;
    private final AuditTrailService audit;
    private final HttpSessionSecurityContextRepository ctxRepo = new HttpSessionSecurityContextRepository();

    public SokonganController(PenggunaRepository penggunaRepo, PenggunaPerananRepository ppRepo,
                              AppUserDetailsService userDetails, ActiveRoleService activeRole,
                              PilihanPenggunaService pilihan, AuditTrailService audit) {
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
        this.userDetails = userDetails;
        this.activeRole = activeRole;
        this.pilihan = pilihan;
        this.audit = audit;
    }

    /** Hanya peranan aktif ADMIN (walau Capaian Modul dikonfigurasi lain). */
    private void wajibAdmin(Authentication auth, HttpSession session) {
        boolean admin = activeRole.aktif(session, auth).map("ADMIN"::equals).orElse(false);
        if (!admin || session.getAttribute(SokonganSession.ATTR_ASAL) != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya pentadbir (bukan dalam mod sokongan)");
        }
    }

    @GetMapping(BASE)
    public String halaman(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Authentication auth, HttpSession session, Model m) {
        wajibAdmin(auth, session);
        m.addAttribute("page", penggunaRepo.cariUntukSokongan(q.trim(),
                PageRequest.of(Math.max(page, 0), 10, Sort.by("nama"))));
        m.addAttribute("q", q);
        m.addAttribute("base", BASE);
        return "sokongan/index";
    }

    @PostMapping(BASE + "/mula")
    public String mula(@RequestParam String noPengenalan, @RequestParam String sebab,
                       Authentication auth, HttpSession session,
                       HttpServletRequest req, HttpServletResponse res, RedirectAttributes ra) {
        wajibAdmin(auth, session);

        String no = noPengenalan.trim();
        String alasan = sebab.trim();
        if (alasan.length() < 5 || alasan.length() > 200) {
            return gagal(ra, "Sebab sokongan mesti 5 hingga 200 aksara.");
        }
        Pengguna sasaran = penggunaRepo.findByNoPengenalan(no).orElse(null);
        if (sasaran == null || !sasaran.isAktif()) return gagal(ra, "Pengguna tidak dijumpai atau tidak aktif.");
        if (sasaran.getNoPengenalan().equals(auth.getName())) return gagal(ra, "Anda tidak boleh menyokong akaun sendiri.");

        List<String> peranan = ppRepo.findByPenggunaId(sasaran.getId()).stream()
                .map(pp -> pp.getPeranan().getKod()).sorted().toList();
        if (peranan.isEmpty()) return gagal(ra, "Pengguna ini tiada peranan.");
        if (peranan.contains("ADMIN")) return gagal(ra, "Tidak dibenarkan menyokong akaun pentadbir.");

        // Rekod DAHULU (pelaku = pentadbir sebenar)
        audit.catat("SOKONGAN_MULA", "Pengguna", String.valueOf(sasaran.getId()),
                "Log masuk sebagai " + no + "; sebab: " + alasan);

        UserDetails ud = userDetails.loadUserByUsername(no);
        Authentication authSasaran = UsernamePasswordAuthenticationToken.authenticated(ud, null, ud.getAuthorities());

        session.setAttribute(SokonganSession.ATTR_ASAL, auth);
        session.setAttribute(SokonganSession.ATTR_PERANAN_ASAL, "ADMIN");
        session.setAttribute(SokonganSession.ATTR_TARGET, no);
        session.setAttribute(SokonganSession.ATTR_SEBAB, alasan);

        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(authSasaran);
        SecurityContextHolder.setContext(ctx);
        req.changeSessionId();
        ctxRepo.saveContext(ctx, req, res);

        // Peranan aktif: yang terakhir digunakan oleh pengguna itu (jika sah), jika tidak yang pertama
        String aktif = pilihan.terakhir(no).filter(peranan::contains).orElse(peranan.get(0));
        req.getSession().setAttribute(ActiveRoleService.ATTR, aktif);
        return "redirect:/dashboard";
    }

    /** Di luar /admin supaya pengguna yang disokong (bukan ADMIN) boleh menamatkan sesi sokongan. */
    @PostMapping("/sokongan/tamat")
    public String tamat(HttpSession session, HttpServletRequest req, HttpServletResponse res) {
        if (!(session.getAttribute(SokonganSession.ATTR_ASAL) instanceof Authentication asal)) {
            return "redirect:/dashboard";
        }
        Object target = session.getAttribute(SokonganSession.ATTR_TARGET);
        // Rekod semasa masih dalam mod sokongan (pelaku = "admin (sokongan: pengguna)")
        audit.catat("SOKONGAN_TAMAT", null, null, "Tamat sokongan untuk " + target);

        String peranan = (String) session.getAttribute(SokonganSession.ATTR_PERANAN_ASAL);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(asal);
        SecurityContextHolder.setContext(ctx);
        req.changeSessionId();
        ctxRepo.saveContext(ctx, req, res);

        HttpSession baru = req.getSession();
        baru.removeAttribute(SokonganSession.ATTR_ASAL);
        baru.removeAttribute(SokonganSession.ATTR_PERANAN_ASAL);
        baru.removeAttribute(SokonganSession.ATTR_TARGET);
        baru.removeAttribute(SokonganSession.ATTR_SEBAB);
        baru.setAttribute(ActiveRoleService.ATTR, peranan == null ? "ADMIN" : peranan);
        return "redirect:" + BASE;
    }

    private String gagal(RedirectAttributes ra, String mesej) {
        ra.addFlashAttribute("err", mesej);
        return "redirect:" + BASE;
    }
}
