package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.security.KunciAkaunService;
import com.samara.myapp.service.ActiveRoleService;
import com.samara.myapp.service.SesiPenggunaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/admin/kawalan-akaun")
public class KawalanAkaunController {
    private static final String BASE = "/admin/kawalan-akaun";
    private static final String ENTITI = "PENGGUNA";

    private final PenggunaRepository penggunaRepo;
    private final AuditTrailService audit;
    private final ActiveRoleService activeRole;
    private final KunciAkaunService kunciAkaun;
    private final SesiPenggunaService sesi;

    public KawalanAkaunController(PenggunaRepository penggunaRepo, AuditTrailService audit,
                                  ActiveRoleService activeRole, KunciAkaunService kunciAkaun,
                                  SesiPenggunaService sesi) {
        this.penggunaRepo = penggunaRepo;
        this.audit = audit;
        this.activeRole = activeRole;
        this.kunciAkaun = kunciAkaun;
        this.sesi = sesi;
    }

    private void wajibAdmin(Authentication auth, HttpSession session) {
        if (!activeRole.aktif(session, auth).map("ADMIN"::equals).orElse(false)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya pentadbir");
        }
    }

    private Pengguna cari(Long id) {
        return penggunaRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pengguna tidak dijumpai: " + id));
    }

    @GetMapping
    public String halaman(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Authentication auth, HttpSession session, Model m) {
        wajibAdmin(auth, session);
        Page<Pengguna> p = q == null || q.isBlank()
                ? penggunaRepo.findAll(PageRequest.of(Math.max(page, 0), 10, Sort.by("nama")))
                : penggunaRepo.findByNoPengenalanContainingIgnoreCaseOrNamaContainingIgnoreCaseOrEmelContainingIgnoreCase(
                        q, q, q, PageRequest.of(Math.max(page, 0), 10, Sort.by("nama")));
        Map<String, KunciAkaunService.Status> kunci = kunciAkaun.statusUntuk(
                p.getContent().stream().map(Pengguna::getNoPengenalan).toList());
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        m.addAttribute("base", BASE);
        m.addAttribute("kunci", kunci);
        return "kawalan-akaun/index";
    }

    @PostMapping("/{id}/buka-kunci")
    public String bukaKunci(@PathVariable Long id, Authentication auth, HttpSession session, RedirectAttributes ra) {
        wajibAdmin(auth, session);
        Pengguna p = cari(id);
        if (kunciAkaun.buka(p.getNoPengenalan())) {
            audit.catatSebagai(auth.getName(), "BUKA_KUNCI", ENTITI, String.valueOf(p.getId()),
                    "No. pengenalan: " + p.getNoPengenalan());
            ra.addFlashAttribute("msg", "Kunci akaun " + p.getNoPengenalan() + " dibuka.");
        } else {
            ra.addFlashAttribute("err", "Akaun " + p.getNoPengenalan() + " tidak mempunyai kunci aktif.");
        }
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/nyahaktif")
    public String nyahaktif(@PathVariable Long id, Authentication auth, HttpSession session, RedirectAttributes ra) {
        wajibAdmin(auth, session);
        Pengguna p = cari(id);
        if (p.getNoPengenalan().equals(auth.getName())) {
            ra.addFlashAttribute("err", "Anda tidak boleh menyahaktifkan akaun sendiri.");
            return "redirect:" + BASE;
        }
        if (!p.isAktif()) {
            ra.addFlashAttribute("err", "Akaun " + p.getNoPengenalan() + " sudah tidak aktif.");
            return "redirect:" + BASE;
        }
        p.setAktif(false);
        penggunaRepo.save(p);
        int ditamatkan = sesi.tamatkanSemua(p.getNoPengenalan(), null);
        audit.catatSebagai(auth.getName(), "NYAHAKTIF_AKAUN", ENTITI, String.valueOf(p.getId()),
                "No. pengenalan: " + p.getNoPengenalan() + "; sesi ditamatkan: " + ditamatkan);
        ra.addFlashAttribute("msg", "Akaun " + p.getNoPengenalan() + " dinyahaktifkan ("
                + ditamatkan + " sesi ditamatkan).");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/aktifkan")
    public String aktifkan(@PathVariable Long id, Authentication auth, HttpSession session, RedirectAttributes ra) {
        wajibAdmin(auth, session);
        Pengguna p = cari(id);
        if (p.isAktif()) {
            ra.addFlashAttribute("err", "Akaun " + p.getNoPengenalan() + " sudah aktif.");
            return "redirect:" + BASE;
        }
        p.setAktif(true);
        penggunaRepo.save(p);
        kunciAkaun.buka(p.getNoPengenalan());
        audit.catatSebagai(auth.getName(), "AKTIFKAN_AKAUN", ENTITI, String.valueOf(p.getId()),
                "No. pengenalan: " + p.getNoPengenalan());
        ra.addFlashAttribute("msg", "Akaun " + p.getNoPengenalan() + " diaktifkan.");
        return "redirect:" + BASE;
    }
}
