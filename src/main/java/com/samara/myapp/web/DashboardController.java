package com.samara.myapp.web;

import com.samara.myapp.domain.Peranan;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.*;
import com.samara.myapp.service.ActiveRoleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
public class DashboardController {
    private final PenggunaRepository penggunaRepo;
    private final PerananRepository perananRepo;
    private final ModulRepository modulRepo;
    private final PenggunaPerananRepository ppRepo;
    private final ActiveRoleService activeRole;

    public DashboardController(PenggunaRepository penggunaRepo, PerananRepository perananRepo,
                               ModulRepository modulRepo, PenggunaPerananRepository ppRepo,
                               ActiveRoleService activeRole) {
        this.penggunaRepo = penggunaRepo;
        this.perananRepo = perananRepo;
        this.modulRepo = modulRepo;
        this.ppRepo = ppRepo;
        this.activeRole = activeRole;
    }

    @GetMapping("/dashboard")
    public String home(Authentication auth, HttpSession session, Model m) {
        var aktif = activeRole.aktif(session, auth);
        if (aktif.isEmpty() && activeRole.roles(auth).size() > 1) return "redirect:/pilih-peranan";

        String nama = penggunaRepo.findByNoPengenalan(auth.getName())
                .map(Pengguna::getNama).orElse(auth.getName());
        boolean admin = aktif.map("ADMIN"::equals).orElse(false);

        int h = LocalTime.now().getHour();
        String salam = h < 12 ? "Selamat pagi" : h < 14 ? "Selamat tengah hari" : h < 19 ? "Selamat petang" : "Selamat malam";

        m.addAttribute("salam", salam);
        m.addAttribute("nama", nama);
        m.addAttribute("noPengenalan", auth.getName());
        m.addAttribute("roles", aktif.map(List::of).orElse(List.of()));
        m.addAttribute("isAdmin", admin);
        m.addAttribute("tarikh", LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("ms-MY"))));

        if (admin) {
            List<Peranan> semua = perananRepo.findAll();
            m.addAttribute("penggunaCount", penggunaRepo.count());
            m.addAttribute("aktifCount", penggunaRepo.countByAktifTrue());
            m.addAttribute("perananCount", semua.size());
            m.addAttribute("modulCount", modulRepo.count());
            m.addAttribute("labels", semua.stream().map(Peranan::getKod).toList());
            m.addAttribute("data", semua.stream().map(r -> ppRepo.countByPerananId(r.getId())).toList());
        }
        return "dashboard";
    }

    @GetMapping("/login")
    public String login() { return "login"; }
}
