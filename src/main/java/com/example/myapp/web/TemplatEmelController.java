package com.example.myapp.web;

import com.example.myapp.domain.TemplatEmel;
import com.example.myapp.repo.TemplatEmelRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/templat-emel")
public class TemplatEmelController {
    private static final String BASE = "/admin/templat-emel";
    private final TemplatEmelRepository repo;

    public TemplatEmelController(TemplatEmelRepository repo) { this.repo = repo; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByKodContainingIgnoreCaseOrNamaContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "templat-emel/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new TemplatEmelForm());
        return "templat-emel/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        TemplatEmel e = repo.findById(id).orElseThrow();
        TemplatEmelForm f = new TemplatEmelForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setNama(e.getNama());
        f.setSubjek(e.getSubjek());
        f.setKandungan(e.getKandungan());
        f.setHtml(e.isHtml());
        f.setAktif(e.isAktif());
        m.addAttribute("form", f);
        return "templat-emel/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") TemplatEmelForm form, BindingResult br, RedirectAttributes ra) {
        if (form.getKod() != null && repo.findByKod(form.getKod())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (br.hasErrors()) return "templat-emel/form";
        TemplatEmel e = form.getId() == null ? new TemplatEmel() : repo.findById(form.getId()).orElseThrow();
        e.setKod(form.getKod());
        e.setNama(form.getNama().trim());
        e.setSubjek(form.getSubjek().trim());
        e.setKandungan(form.getKandungan());
        e.setHtml(form.isHtml());
        e.setAktif(form.isAktif());
        repo.save(e);
        ra.addFlashAttribute("msg", "Templat emel berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            repo.deleteById(id);
            repo.flush();
            ra.addFlashAttribute("msg", "Templat dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Templat tidak boleh dipadam.");
        }
        return "redirect:" + BASE;
    }
}
