package com.samara.myapp.web;

import com.samara.myapp.domain.Modul;
import com.samara.myapp.repo.ModulRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/modul")
public class ModulController {
    private static final String BASE = "/admin/modul";
    private final ModulRepository repo;

    public ModulController(ModulRepository repo) { this.repo = repo; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "modul/list";
    }

    private void options(Model m) {
        m.addAttribute("modulList", repo.findAll(Sort.by("kod")));
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new ModulForm());
        options(m);
        return "modul/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Modul e = repo.findById(id).orElseThrow();
        ModulForm f = new ModulForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setKeterangan(e.getKeterangan());
        f.setSusunan(e.getSusunan());
        f.setIdModul(e.getParent() != null ? e.getParent().getId() : null);
        f.setUrl(e.getUrl());
        f.setIkon(e.getIkon());
        m.addAttribute("form", f);
        options(m);
        return "modul/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") ModulForm form, BindingResult br,
                       Model m, RedirectAttributes ra) {
        if (form.getKod() != null && repo.findByKod(form.getKod())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (form.getId() != null && form.getId().equals(form.getIdModul())) {
            br.rejectValue("idModul", "self", "Modul induk tidak boleh diri sendiri");
        }
        // Halang kitaran hierarki (A induk B, B induk A) yang akan menyebabkan menu gelung tak terhingga
        if (form.getId() != null && form.getIdModul() != null && !br.hasFieldErrors("idModul")) {
            Modul induk = repo.findById(form.getIdModul()).orElse(null);
            int kedalaman = 0;
            while (induk != null && kedalaman++ < 50) {
                if (induk.getId().equals(form.getId())) {
                    br.rejectValue("idModul", "kitaran",
                            "Modul induk ini berada di bawah modul berkenaan (kitaran hierarki).");
                    break;
                }
                induk = induk.getParent();
            }
        }
        if (br.hasErrors()) {
            options(m);
            return "modul/form";
        }
        Modul e = form.getId() == null ? new Modul() : repo.findById(form.getId()).orElseThrow();
        e.setKod(form.getKod());
        e.setKeterangan(form.getKeterangan());
        e.setSusunan(form.getSusunan());
        e.setParent(form.getIdModul() == null ? null : repo.findById(form.getIdModul()).orElseThrow());
        e.setUrl(PageUtil.blank(form.getUrl()) ? null : form.getUrl().trim());
        e.setIkon(PageUtil.blank(form.getIkon()) ? null : form.getIkon().trim());
        repo.save(e);
        ra.addFlashAttribute("msg", "Modul berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            repo.deleteById(id);
            repo.flush();
            ra.addFlashAttribute("msg", "Modul dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Modul tidak boleh dipadam kerana ada submodul atau capaian.");
        }
        return "redirect:" + BASE;
    }
}
