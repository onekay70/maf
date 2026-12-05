package com.example.myapp.web;

import com.example.myapp.domain.kod.KodBase;
import com.example.myapp.domain.kod.KodBerinduk;
import com.example.myapp.domain.kod.KodJenis;
import com.example.myapp.service.KodService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/kod/{jenis}")
public class KodController {
    public record Pilihan(Long id, String kod, String keterangan) {}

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
        Page<KodBase> p = service.search(j, q, PageRequest.of(Math.max(page, 0), 10));
        m.addAttribute("page", p);
        m.addAttribute("q", q);
        if (j.getInduk() != null) {
            List<Long> ids = p.getContent().stream()
                    .map(e -> e instanceof KodBerinduk b ? b.getIdInduk() : null).toList();
            m.addAttribute("indukLabel", service.labelInduk(j, ids));
        }
        return "kod/list";
    }

    private String borang(KodJenis j, KodForm form, Model m) {
        m.addAttribute("form", form);
        m.addAttribute("levels", j.getRantai());
        m.addAttribute("rantaiId", service.rantaiId(j, form.getIdInduk()));
        return "kod/form";
    }

    @GetMapping("/new")
    public String create(@PathVariable String jenis, Model m) {
        return borang(KodJenis.fromSlug(jenis), new KodForm(), m);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable String jenis, @PathVariable Long id, Model m) {
        KodJenis j = KodJenis.fromSlug(jenis);
        KodBase e = service.get(j, id);
        KodForm f = new KodForm();
        f.setId(e.getId());
        f.setKod(e.getKod());
        f.setKeterangan(e.getKeterangan());
        f.setTurutan(e.getTurutan());
        f.setFlagAktif(e.isFlagAktif());
        if (e instanceof KodBerinduk b) f.setIdInduk(b.getIdInduk());
        return borang(j, f, m);
    }

    /** Pilihan untuk dropdown berantai. tahap = indeks dalam rantai leluhur (0 = akar). */
    @GetMapping("/pilihan")
    @ResponseBody
    public List<Pilihan> pilihan(@PathVariable String jenis, @RequestParam int tahap,
                                 @RequestParam(required = false) Long induk) {
        List<KodJenis> rantai = KodJenis.fromSlug(jenis).getRantai();
        if (tahap < 0 || tahap >= rantai.size()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return service.pilihan(rantai.get(tahap), tahap == 0 ? null : induk).stream()
                .map(e -> new Pilihan(e.getId(), e.getKod(), e.getKeterangan())).toList();
    }

    @PostMapping
    public String save(@PathVariable String jenis, @Valid @ModelAttribute("form") KodForm form,
                       BindingResult br, Model m, RedirectAttributes ra) {
        KodJenis j = KodJenis.fromSlug(jenis);
        if (form.getKod() != null && service.kodTaken(j, form.getKod(), form.getId())) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (j.getInduk() != null && !service.indukWujud(j, form.getIdInduk())) {
            br.rejectValue("idInduk", "induk", j.getInduk().getLabel() + " induk wajib dipilih");
        }
        if (br.hasErrors()) {
            m.addAttribute("levels", j.getRantai());
            m.addAttribute("rantaiId", service.rantaiId(j, form.getIdInduk()));
            return "kod/form";
        }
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
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam kerana masih digunakan (cth masih mempunyai kod di bawahnya).");
        }
        return "redirect:/admin/kod/" + j.getSlug();
    }
}
