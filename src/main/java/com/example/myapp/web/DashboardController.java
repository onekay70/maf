package com.example.myapp.web;

import com.example.myapp.domain.Peranan;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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

    public DashboardController(PenggunaRepository penggunaRepo, PerananRepository perananRepo,
                               ModulRepository modulRepo, PenggunaPerananRepository ppRepo) {
        this.penggunaRepo = penggunaRepo;
        this.perananRepo = perananRepo;
        this.modulRepo = modulRepo;
        this.ppRepo = ppRepo;
    }

    @GetMapping("/dashboard")
    public String home(Authentication auth, Model m) {
        String nama = penggunaRepo.findByNoPengenalan(auth.getName())
                .map(Pengguna::getNama).orElse(auth.getName());
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5)).toList();
        boolean admin = roles.contains("ADMIN");

        int h = LocalTime.now().getHour();
        String salam = h < 12 ? "Selamat pagi" : h < 14 ? "Selamat tengah hari" : h < 19 ? "Selamat petang" : "Selamat malam";

        m.addAttribute("salam", salam);
        m.addAttribute("nama", nama);
        m.addAttribute("noPengenalan", auth.getName());
        m.addAttribute("roles", roles);
        m.addAttribute("isAdmin", admin);
        m.addAttribute("tarikh", LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("ms-MY"))));

        if (admin) {
            List<Peranan> semua = perananRepo.findAll();
            m.addAttribute("penggunaCount", penggunaRepo.count());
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
