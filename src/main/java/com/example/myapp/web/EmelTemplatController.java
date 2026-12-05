package com.example.myapp.web;

import com.example.myapp.domain.EmelTemplat;
import com.example.myapp.repo.EmelTemplatRepository;
import com.example.myapp.service.EmelKomunikasiService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/komunikasi/templat")
public class EmelTemplatController {
    private static final String BASE = "/admin/komunikasi/templat";
    private final EmelTemplatRepository repo;
    private final EmelKomunikasiService emel;

    public EmelTemplatController(EmelTemplatRepository repo, EmelKomunikasiService emel) {
        this.repo = repo;
        this.emel = emel;
    }

    @ModelAttribute("base")
    String base() { return BASE; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        var p = PageUtil.blank(q) ? repo.findAll(PageUtil.of(page))
                : repo.findByKodContainingIgnoreCaseOrNamaContainingIgnoreCaseOrSubjekContainingIgnoreCase(q, q, q, PageUtil.of(page));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        return "komunikasi/templat-list";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("form", new EmelTemplatForm());
        m.addAttribute("pemegang", EmelKomunikasiService.pemegangPaparan());
        return "komunikasi/templat-form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        EmelTemplat e = repo.findById(id).orElseThrow();
        EmelTemplatForm f = new EmelTemplatForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setNama(e.getNama());
        f.setSubjek(e.getSubjek());
        f.setKandungan(e.getKandungan());
        f.setFormat(e.getFormat());
        f.setAktif(e.isAktif());
        m.addAttribute("form", f);
        m.addAttribute("pemegang", EmelKomunikasiService.pemegangPaparan());
        return "komunikasi/templat-form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") EmelTemplatForm form, BindingResult br,
                       Model m, RedirectAttributes ra) {
        if (form.getKod() != null && repo.findByKodIgnoreCase(form.getKod())
                .filter(x -> !x.getId().equals(form.getId())).isPresent()) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (br.hasErrors()) {
            m.addAttribute("pemegang", EmelKomunikasiService.pemegangPaparan());
            return "komunikasi/templat-form";
        }
        EmelTemplat e = form.getId() == null ? new EmelTemplat() : repo.findById(form.getId()).orElseThrow();
        e.setKod(form.getKod().toUpperCase());
        e.setNama(form.getNama().trim());
        e.setSubjek(form.getSubjek().trim());
        e.setKandungan(form.getKandungan());
        e.setFormat(form.getFormat());
        e.setAktif(form.isAktif());
        repo.save(e);
        ra.addFlashAttribute("msg", "Templat emel berjaya disimpan.");
        return "redirect:" + BASE;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        repo.deleteById(id);
        ra.addFlashAttribute("msg", "Templat emel dipadam.");
        return "redirect:" + BASE;
    }

    @PostMapping("/pratonton")
    @ResponseBody
    public EmelKomunikasiService.Pratonton pratonton(@RequestParam(defaultValue = "") String subjek,
                                                     @RequestParam(defaultValue = "") String kandungan,
                                                     @RequestParam(defaultValue = "TEKS") String format) {
        return emel.pratonton(subjek, kandungan, format);
    }
}
