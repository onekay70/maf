package com.example.myapp.web;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.security.SokonganSession;
import com.example.myapp.service.ActiveRoleService;
import com.example.myapp.service.PilihanPenggunaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class PerananAktifController {
    private final ActiveRoleService activeRole;
    private final PerananRepository perananRepo;
    private final AuditTrailService audit;
    private final PilihanPenggunaService pilihan;

    public PerananAktifController(ActiveRoleService activeRole, PerananRepository perananRepo,
                                  AuditTrailService audit, PilihanPenggunaService pilihan) {
        this.activeRole = activeRole;
        this.perananRepo = perananRepo;
        this.audit = audit;
        this.pilihan = pilihan;
    }

    @GetMapping("/pilih-peranan")
    public String pilih(Authentication auth, Model m) {
        List<String> roles = activeRole.roles(auth);
        if (roles.size() <= 1) return "redirect:/dashboard";
        m.addAttribute("perananList", perananRepo.findByKodIn(roles));
        return "auth/pilih-peranan";
    }

    @PostMapping("/peranan-aktif")
    public String tukar(@RequestParam String kod, Authentication auth, HttpSession session) {
        if (activeRole.tetapkan(session, auth, kod)) {
            audit.catat("TUKAR_PERANAN", null, null, "Peranan aktif: " + kod);
            // Dalam mod sokongan, jangan ubah peranan terakhir milik pengguna yang disokong
            if (session.getAttribute(SokonganSession.ATTR_ASAL) == null) {
                pilihan.simpan(auth.getName(), kod);
            }
        }
        return "redirect:/dashboard";
    }
}
