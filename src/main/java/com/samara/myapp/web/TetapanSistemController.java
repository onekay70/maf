package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.service.ActiveRoleService;
import com.samara.myapp.service.TetapanSistemService;
import com.samara.myapp.service.TetapanSistemService.Fitur;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/tetapan")
public class TetapanSistemController {
    private final TetapanSistemService svc;
    private final ActiveRoleService activeRole;
    private final AuditTrailService audit;

    public TetapanSistemController(TetapanSistemService svc, ActiveRoleService activeRole, AuditTrailService audit) {
        this.svc = svc;
        this.activeRole = activeRole;
        this.audit = audit;
    }

    private void wajibAdmin(Authentication auth, HttpSession session) {
        if (!activeRole.aktif(session, auth).map("ADMIN"::equals).orElse(false)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya pentadbir");
        }
    }

    @GetMapping
    public String halaman(Authentication auth, HttpSession session, Model m) {
        wajibAdmin(auth, session);
        m.addAttribute("senarai", svc.status());
        return "tetapan/index";
    }

    @PostMapping
    public String simpan(@RequestParam Map<String, String> p, Authentication auth, HttpSession session,
                         RedirectAttributes ra) {
        wajibAdmin(auth, session);
        List<String> ubah = new ArrayList<>();
        for (Fitur f : Fitur.values()) {
            String v = p.get(f.getKod());
            if (!"YA".equals(v) && !"TIDAK".equals(v)) continue;
            if (svc.dikunci(f)) continue;
            boolean baru = "YA".equals(v);
            if (svc.dbNilai(f) != baru) {
                svc.tetapkan(f, baru, auth.getName());
                ubah.add(f.getKod() + "=" + v);
            }
        }
        if (!ubah.isEmpty()) audit.catat("UBAH_TETAPAN", null, null, String.join("; ", ubah));
        ra.addFlashAttribute("msg", ubah.isEmpty() ? "Tiada perubahan." : "Tetapan disimpan. Berkuat kuasa dalam masa 30 saat.");
        return "redirect:/admin/tetapan";
    }
}
