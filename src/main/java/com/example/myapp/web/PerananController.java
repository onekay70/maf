package com.example.myapp.web;

import com.example.myapp.domain.Peranan;
import com.example.myapp.repo.PerananRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/peranan")
public class PerananController {
    private static final String BASE = "/admin/peranan";
    private final PerananRepository repo;

    public PerananController(PerananRepository repo) { this.repo = repo; }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "peranan/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new KodForm());
        return "peranan/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Peranan e = repo.findById(id).orElseThrow();
        KodForm f = new KodForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setKeterangan(e.getKeterangan());
        m.addAttribute("form", f);
        return "peranan/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") KodForm form, BindingResult br, RedirectAttributes ra) {
        if (form.getKod() != null && repo.findByKod(form.getKod())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (br.hasErrors()) return "peranan/form";
        Peranan e = form.getId() == null ? new Peranan() : repo.findById(form.getId()).orElseThrow();
        e.setKod(form.getKod());
        e.setKeterangan(form.getKeterangan());
        repo.save(e);
        ra.addFlashAttribute("msg", "Peranan berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            repo.deleteById(id);
            repo.flush();
            ra.addFlashAttribute("msg", "Peranan dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Peranan tidak boleh dipadam kerana masih digunakan.");
        }
        return "redirect:" + BASE;
    }
}
