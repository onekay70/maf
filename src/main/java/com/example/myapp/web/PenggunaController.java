package com.example.myapp.web;

import com.example.myapp.domain.Peranan;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.service.PenggunaService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/pengguna")
public class PenggunaController {
    private static final String BASE = "/admin/pengguna";
    private final PenggunaService service;
    private final PerananRepository perananRepo;

    public PenggunaController(PenggunaService service, PerananRepository perananRepo) {
        this.service = service;
        this.perananRepo = perananRepo;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @ModelAttribute("perananList")
    List<Peranan> perananList() { return perananRepo.findAll(Sort.by("kod")); }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", service.search(q, PageUtil.of(page)));
        m.addAttribute("q", q);
        return "pengguna/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        PenggunaForm f = new PenggunaForm();
        f.setIdPeranan(new ArrayList<>());
        m.addAttribute("form", f);
        return "pengguna/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Pengguna p = service.get(id);
        PenggunaForm f = new PenggunaForm();
        f.setId(p.getId());
        f.setNoPengenalan(p.getNoPengenalan());
        f.setEmel(p.getEmel());
        f.setNama(p.getNama());
        f.setNoTelefon(p.getNoTelefon());
        f.setAktif(p.isAktif());
        f.setIdPeranan(new ArrayList<>(service.idPeranan(id)));
        m.addAttribute("form", f);
        return "pengguna/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") PenggunaForm form, BindingResult br,
                       Authentication auth, RedirectAttributes ra) {
        if (form.getNoPengenalan() != null && service.noTaken(form.getNoPengenalan(), form.getId())) {
            br.rejectValue("noPengenalan", "dup", "No. pengenalan sudah digunakan");
        }
        if (form.getId() == null && PageUtil.blank(form.getKataLaluan())) {
            br.rejectValue("kataLaluan", "req", "Kata laluan wajib untuk pengguna baru");
        }
        // Elak pentadbir mengunci dirinya sendiri keluar
        if (form.getId() != null && form.getIdPeranan() != null && !br.hasFieldErrors("idPeranan")) {
            Pengguna sedia = service.get(form.getId());
            if (sedia.getNoPengenalan().equals(auth.getName())) {
                Long idAdmin = perananRepo.findByKod("ADMIN").map(Peranan::getId).orElse(null);
                boolean dahAdmin = idAdmin != null && service.idPeranan(sedia.getId()).contains(idAdmin);
                if (dahAdmin && !form.getIdPeranan().contains(idAdmin)) {
                    br.rejectValue("idPeranan", "self", "Anda tidak boleh membuang peranan ADMIN daripada akaun sendiri");
                }
                if (!form.isAktif()) {
                    br.rejectValue("aktif", "self", "Anda tidak boleh menyahaktifkan akaun sendiri");
                }
            }
        }
        if (br.hasErrors()) return "pengguna/form";
        service.save(form);
        ra.addFlashAttribute("msg", "Pengguna berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (service.get(id).getNoPengenalan().equals(auth.getName())) {
            ra.addFlashAttribute("err", "Anda tidak boleh memadam akaun sendiri.");
            return "redirect:" + BASE;
        }
        try {
            service.delete(id);
            ra.addFlashAttribute("msg", "Pengguna dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Pengguna tidak boleh dipadam kerana masih digunakan.");
        }
        return "redirect:" + BASE;
    }
}
