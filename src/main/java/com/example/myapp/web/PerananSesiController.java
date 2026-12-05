package com.example.myapp.web;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.domain.Peranan;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.security.PerananSesiService;
import com.example.myapp.security.SesiAttr;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class PerananSesiController {
    private final PerananSesiService peranan;
    private final PerananRepository perananRepo;
    private final AuditTrailService audit;

    public PerananSesiController(PerananSesiService peranan, PerananRepository perananRepo, AuditTrailService audit) {
        this.peranan = peranan;
        this.perananRepo = perananRepo;
        this.audit = audit;
    }

    @SuppressWarnings("unchecked")
    private List<String> semua(HttpSession s) {
        return s.getAttribute(SesiAttr.PERANAN_SEMUA) instanceof List<?> l ? (List<String>) l : List.of();
    }

    @GetMapping("/pilih-peranan")
    public String pilih(Authentication auth, HttpSession session, Model m) {
        List<String> kods = semua(session);
        if (kods.size() <= 1) return "redirect:/dashboard";
        List<Peranan> pilihan = kods.stream().map(k -> perananRepo.findByKod(k).orElse(null))
                .filter(p -> p != null).toList();
        m.addAttribute("pilihan", pilihan);
        m.addAttribute("aktif", peranan.daripada(auth).stream().findFirst().orElse(null));
        return "auth/pilih-peranan";
    }

    @PostMapping("/peranan/tukar")
    public String tukar(@RequestParam String kod, Authentication auth, HttpSession session,
                        HttpServletRequest req, HttpServletResponse res, RedirectAttributes ra) {
        if (!semua(session).contains(kod)) {
            ra.addFlashAttribute("err", "Peranan tidak sah.");
            return "redirect:/dashboard";
        }
        String lama = peranan.daripada(auth).stream().findFirst().orElse("-");
        peranan.tetapkan(req, res, peranan.denganPeranan(auth, kod));
        audit.catatSebagai(auth.getName(), "TUKAR_PERANAN", null, null, lama + " \u2192 " + kod);
        ra.addFlashAttribute("msg", "Anda kini menggunakan peranan " + kod + ".");
        return "redirect:/dashboard";
    }
}
