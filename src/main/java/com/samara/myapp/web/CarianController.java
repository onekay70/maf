package com.samara.myapp.web;

import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.service.ActiveRoleService;
import com.samara.myapp.service.MenuItem;
import com.samara.myapp.service.MenuService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;

/** Carian global: modul yang boleh diakses (semua peranan) dan pengguna (pentadbir). */
@Controller
@RequestMapping("/admin/carian")
public class CarianController {

    private final MenuService menuService;
    private final ActiveRoleService activeRole;
    private final PenggunaRepository penggunaRepo;

    public CarianController(MenuService menuService, ActiveRoleService activeRole, PenggunaRepository penggunaRepo) {
        this.menuService = menuService;
        this.activeRole = activeRole;
        this.penggunaRepo = penggunaRepo;
    }

    @GetMapping
    public String cari(@RequestParam(defaultValue = "") String q, Authentication auth, HttpSession session, Model m) {
        String query = q == null ? "" : q.trim();
        boolean admin = activeRole.aktif(session, auth).map("ADMIN"::equals).orElse(false);

        List<MenuItem> modul = new ArrayList<>();
        if (!query.isEmpty()) {
            List<MenuItem> menu = activeRole.aktif(session, auth)
                    .map(a -> menuService.build(List.of(a), "/admin/carian"))
                    .orElse(List.of());
            kumpul(menu, query.toLowerCase(), modul);
        }

        m.addAttribute("q", query);
        m.addAttribute("isAdmin", admin);
        m.addAttribute("modul", modul);
        if (admin && !query.isEmpty()) {
            m.addAttribute("pengguna", penggunaRepo
                    .findTop10ByNamaContainingIgnoreCaseOrNoPengenalanContainingIgnoreCaseOrEmelContainingIgnoreCase(
                            query, query, query));
        }
        return "carian/index";
    }

    private void kumpul(List<MenuItem> items, String q, List<MenuItem> hasil) {
        for (MenuItem item : items) {
            if (item.getUrl() != null && item.getLabel() != null
                    && item.getLabel().toLowerCase().contains(q)) {
                hasil.add(item);
            }
            kumpul(item.getChildren(), q, hasil);
        }
    }
}
