package com.example.myapp.web;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.service.PenggunaService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/pengguna")
public class PenggunaController {
    private static final String BASE = "/admin/pengguna";
    private final PenggunaService service;

    public PenggunaController(PenggunaService service) { this.service = service; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", service.search(q, PageUtil.of(page)));
        m.addAttribute("q", q);
        return "pengguna/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new PenggunaForm());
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
        m.addAttribute("form", f);
        return "pengguna/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") PenggunaForm form, BindingResult br, RedirectAttributes ra) {
        if (form.getNoPengenalan() != null && service.noTaken(form.getNoPengenalan(), form.getId())) {
            br.rejectValue("noPengenalan", "dup", "No. pengenalan sudah digunakan");
        }
        if (form.getId() == null && PageUtil.blank(form.getKataLaluan())) {
            br.rejectValue("kataLaluan", "req", "Kata laluan wajib untuk pengguna baru");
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
