package com.samara.myapp.modul.@@PKG@@;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/@@SLUG@@")
public class @@ENTITY@@Controller {
    private static final String BASE = "/admin/@@SLUG@@";
    private final @@ENTITY@@Service service;

    public @@ENTITY@@Controller(@@ENTITY@@Service service) { this.service = service; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", service.cari(q, PageRequest.of(Math.max(page, 0), 10, Sort.by("id"))));
        m.addAttribute("q", q);
        return "modul/@@PKG@@/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new @@ENTITY@@Form());
@@CONTROLLER_PILIHAN@@        return "modul/@@PKG@@/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        m.addAttribute("form", service.kepadaForm(service.get(id)));
@@CONTROLLER_PILIHAN@@        return "modul/@@PKG@@/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") @@ENTITY@@Form form, BindingResult br, RedirectAttributes ra) {
@@CONTROLLER_UNIK_CHECKS@@
        if (br.hasErrors()) return "modul/@@PKG@@/form";
        service.simpan(form);
        ra.addFlashAttribute("msg", "@@LABEL@@ berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.padam(id);
            ra.addFlashAttribute("msg", "@@LABEL@@ dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "@@LABEL@@ tidak boleh dipadam kerana masih digunakan.");
        }
        return "redirect:" + BASE;
    }
}
