package com.example.myapp.web;

import com.example.myapp.domain.PenggunaPeranan;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.repo.PerananRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/peranan-pengguna")
public class PenggunaPerananController {
    private static final String BASE = "/admin/peranan-pengguna";
    private final PenggunaPerananRepository repo;
    private final PenggunaRepository penggunaRepo;
    private final PerananRepository perananRepo;

    public PenggunaPerananController(PenggunaPerananRepository repo, PenggunaRepository penggunaRepo,
                                     PerananRepository perananRepo) {
        this.repo = repo;
        this.penggunaRepo = penggunaRepo;
        this.perananRepo = perananRepo;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByPenggunaNoPengenalanContainingIgnoreCaseOrPenggunaNamaContainingIgnoreCaseOrPerananKodContainingIgnoreCase(
                        q, q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "peranan-pengguna/list";
    }

    private void options(Model m) {
        m.addAttribute("penggunaList", penggunaRepo.findAll());
        m.addAttribute("perananList", perananRepo.findAll());
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new PenggunaPerananForm());
        options(m);
        return "peranan-pengguna/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        PenggunaPeranan e = repo.findById(id).orElseThrow();
        PenggunaPerananForm f = new PenggunaPerananForm();
        f.setId(e.getId());
        f.setIdPengguna(e.getPengguna().getId());
        f.setIdPeranan(e.getPeranan().getId());
        m.addAttribute("form", f);
        options(m);
        return "peranan-pengguna/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") PenggunaPerananForm form, BindingResult br,
                       Model m, RedirectAttributes ra) {
        if (!br.hasErrors() && repo.findByPenggunaIdAndPerananId(form.getIdPengguna(), form.getIdPeranan())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("idPeranan", "dup", "Pengguna sudah mempunyai peranan ini");
        }
        if (br.hasErrors()) {
            options(m);
            return "peranan-pengguna/form";
        }
        PenggunaPeranan e = form.getId() == null ? new PenggunaPeranan() : repo.findById(form.getId()).orElseThrow();
        e.setPengguna(penggunaRepo.findById(form.getIdPengguna()).orElseThrow());
        e.setPeranan(perananRepo.findById(form.getIdPeranan()).orElseThrow());
        repo.save(e);
        ra.addFlashAttribute("msg", "Peranan pengguna berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            repo.deleteById(id);
            repo.flush();
            ra.addFlashAttribute("msg", "Rekod dipadam.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam.");
        }
        return "redirect:" + BASE;
    }
}
