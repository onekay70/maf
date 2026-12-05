package com.example.myapp.web;

import com.example.myapp.domain.Katalog;
import com.example.myapp.repo.KatalogRepository;
import com.example.myapp.service.ImejService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/katalog")
public class KatalogAdminController {
    private static final String BASE = "/admin/katalog";
    private final KatalogRepository repo;
    private final ImejService imej;

    public KatalogAdminController(KatalogRepository repo, ImejService imej) {
        this.repo = repo;
        this.imej = imej;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByTajukContainingIgnoreCaseOrKategoriContainingIgnoreCase(q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "katalog/list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new KatalogForm());
        return "katalog/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Katalog e = repo.findById(id).orElseThrow();
        KatalogForm f = new KatalogForm();
        f.setId(e.getId());
        f.setTajuk(e.getTajuk());
        f.setKeterangan(e.getKeterangan());
        f.setKategori(e.getKategori());
        f.setImejUrl(e.getImejUrl());
        f.setTurutan(e.getTurutan() == null ? 0 : e.getTurutan());
        f.setAktif(e.isAktif());
        m.addAttribute("form", f);
        return "katalog/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") KatalogForm form, BindingResult br,
                       @RequestParam(value = "imej", required = false) MultipartFile fail,
                       RedirectAttributes ra) {
        if (br.hasErrors()) return "katalog/form";

        String imejBaru = null;
        if (fail != null && !fail.isEmpty()) {
            try {
                imejBaru = imej.simpan(fail);
            } catch (IllegalArgumentException ex) {
                br.reject("imej", ex.getMessage());
                return "katalog/form";
            }
        }

        Katalog e = form.getId() == null ? new Katalog() : repo.findById(form.getId()).orElseThrow();
        String lama = e.getImejUrl();
        e.setTajuk(form.getTajuk().trim());
        e.setKeterangan(PageUtil.blank(form.getKeterangan()) ? null : form.getKeterangan().trim());
        e.setKategori(PageUtil.blank(form.getKategori()) ? null : form.getKategori().trim());
        e.setTurutan(form.getTurutan());
        e.setAktif(form.isAktif());

        if (imejBaru != null) e.setImejUrl(imejBaru);
        else if (form.isBuangImej()) e.setImejUrl(null);
        else e.setImejUrl(PageUtil.blank(form.getImejUrl()) ? null : form.getImejUrl().trim());

        repo.save(e);
        if (lama != null && !lama.equals(e.getImejUrl())) imej.padam(lama);
        ra.addFlashAttribute("msg", "Katalog berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        Katalog e = repo.findById(id).orElseThrow();
        String url = e.getImejUrl();
        repo.delete(e);
        imej.padam(url);
        ra.addFlashAttribute("msg", "Katalog dipadam.");
        return "redirect:" + BASE;
    }
}
