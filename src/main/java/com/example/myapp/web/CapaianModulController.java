package com.example.myapp.web;

import com.example.myapp.domain.CapaianModul;
import com.example.myapp.repo.CapaianModulRepository;
import com.example.myapp.repo.ModulRepository;
import com.example.myapp.repo.PerananRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/capaian-modul")
public class CapaianModulController {
    private static final String BASE = "/admin/capaian-modul";
    private final CapaianModulRepository repo;
    private final ModulRepository modulRepo;
    private final PerananRepository perananRepo;

    public CapaianModulController(CapaianModulRepository repo, ModulRepository modulRepo, PerananRepository perananRepo) {
        this.repo = repo;
        this.modulRepo = modulRepo;
        this.perananRepo = perananRepo;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByModulKodContainingIgnoreCaseOrPerananKodContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "capaian-modul/list";
    }

    private void options(Model m) {
        m.addAttribute("modulList", modulRepo.findAll(Sort.by("kod")));
        m.addAttribute("perananList", perananRepo.findAll(Sort.by("kod")));
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new CapaianForm());
        options(m);
        return "capaian-modul/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        CapaianModul e = repo.findById(id).orElseThrow();
        CapaianForm f = new CapaianForm();
        f.setId(e.getId());
        f.setIdModul(e.getModul().getId());
        f.setIdPeranan(e.getPeranan().getId());
        f.setSusunan(e.getSusunan());
        m.addAttribute("form", f);
        options(m);
        return "capaian-modul/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") CapaianForm form, BindingResult br,
                       Model m, RedirectAttributes ra) {
        if (!br.hasErrors() && repo.findByModulIdAndPerananId(form.getIdModul(), form.getIdPeranan())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("idPeranan", "dup", "Capaian untuk modul dan peranan ini sudah wujud");
        }
        if (br.hasErrors()) {
            options(m);
            return "capaian-modul/form";
        }
        CapaianModul e = form.getId() == null ? new CapaianModul() : repo.findById(form.getId()).orElseThrow();
        e.setModul(modulRepo.findById(form.getIdModul()).orElseThrow());
        e.setPeranan(perananRepo.findById(form.getIdPeranan()).orElseThrow());
        e.setSusunan(form.getSusunan());
        repo.save(e);
        ra.addFlashAttribute("msg", "Capaian modul berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            repo.deleteById(id);
            repo.flush();
            ra.addFlashAttribute("msg", "Capaian dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam.");
        }
        return "redirect:" + BASE;
    }
}
