package com.example.myapp.web;

import com.example.myapp.domain.kod.KodBase;
import com.example.myapp.domain.kod.KodJenis;
import com.example.myapp.service.KodService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/kod/{jenis}")
public class KodController {
    private final KodService service;

    public KodController(KodService service) { this.service = service; }

    @ModelAttribute
    void common(@PathVariable String jenis, Model m) {
        KodJenis j = KodJenis.fromSlug(jenis);
        m.addAttribute("jenis", j);
        m.addAttribute("base", "/admin/kod/" + j.getSlug());
    }

    @GetMapping
    public String list(@PathVariable String jenis, @RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page, Model m) {
        KodJenis j = KodJenis.fromSlug(jenis);
        m.addAttribute("page", service.search(j, q, PageRequest.of(Math.max(page, 0), 10)));
        m.addAttribute("q", q);
        return "kod/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new KodForm());
        return "kod/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable String jenis, @PathVariable Long id, Model m) {
        KodBase e = service.get(KodJenis.fromSlug(jenis), id);
        KodForm f = new KodForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setKeterangan(e.getKeterangan());
        f.setTurutan(e.getTurutan());
        f.setFlagAktif(e.isFlagAktif());
        m.addAttribute("form", f);
        return "kod/form";
    }

    @PostMapping
    public String save(@PathVariable String jenis, @Valid @ModelAttribute("form") KodForm form,
                       BindingResult br, RedirectAttributes ra) {
        KodJenis j = KodJenis.fromSlug(jenis);
        if (form.getKod() != null && service.kodTaken(j, form.getKod(), form.getId())) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (br.hasErrors()) return "kod/form";
        service.save(j, form);
        ra.addFlashAttribute("msg", j.getLabel() + " berjaya disimpan.");
        return "redirect:/admin/kod/" + j.getSlug();
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String jenis, @PathVariable Long id, RedirectAttributes ra) {
        KodJenis j = KodJenis.fromSlug(jenis);
        try {
            service.delete(j, id);
            ra.addFlashAttribute("msg", "Rekod dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam kerana masih digunakan.");
        }
        return "redirect:/admin/kod/" + j.getSlug();
    }
}
