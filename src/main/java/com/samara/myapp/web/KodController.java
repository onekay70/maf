package com.samara.myapp.web;

import com.samara.myapp.domain.kod.KodBase;
import com.samara.myapp.domain.kod.KodJenis;
import com.samara.myapp.service.KodService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

@Controller
@RequestMapping("/admin/kod/{jenis}")
public class KodController {
    private final KodService service;

    public record PilihanDto(Long id, String kod, String keterangan) {}

    public KodController(KodService service) { this.service = service; }

    @ModelAttribute
    void common(@PathVariable String jenis, Model m) {
        KodJenis j = KodJenis.fromSlug(jenis);
        m.addAttribute("jenis", j);
        m.addAttribute("base", "/admin/kod/" + j.getSlug());
        m.addAttribute("ancestors", j.getRantai());
        m.addAttribute("jenisSemua", KodJenis.values());
    }

    /** Sediakan dropdown berantai. idInduk = induk terus (peringkat paling bawah) atau null. */
    private void sediakanDropdown(KodJenis j, Long idInduk, Model m) {
        List<KodJenis> rantai = j.getRantai();
        List<Long> ids = new LinkedList<>();
        if (j.isBerinduk() && idInduk != null) {
            try {
                KodBase cur = service.get(j.getIndukJenis(), idInduk);
                while (cur != null) {
                    ids.add(0, cur.getId());
                    cur = cur.getInduk();
                }
            } catch (IllegalArgumentException ignored) {
                ids.clear();
            }
        }
        List<List<KodBase>> pilihan = new ArrayList<>();
        for (int i = 0; i < rantai.size(); i++) {
            if (i == 0) pilihan.add(service.pilihan(rantai.get(0), null));
            else if (ids.size() >= i) pilihan.add(service.pilihan(rantai.get(i), ids.get(i - 1)));
            else pilihan.add(List.of());
        }
        m.addAttribute("pilihan", pilihan);
        m.addAttribute("rantai", ids);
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
    public String create(@PathVariable String jenis, Model m) {
        sediakanDropdown(KodJenis.fromSlug(jenis), null, m);
        m.addAttribute("form", new KodForm());
        return "kod/form";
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
        f.setIdInduk(e.getInduk() == null ? null : e.getInduk().getId());
        sediakanDropdown(j, f.getIdInduk(), m);
        m.addAttribute("form", f);
        return "kod/form";
    }

    /** Pilihan untuk dropdown berantai: anak-anak jenis {ancestor} bagi induk terpilih. */
    @GetMapping("/pilihan/{ancestor}")
    @ResponseBody
    public List<PilihanDto> pilihan(@PathVariable String jenis, @PathVariable String ancestor,
                                    @RequestParam(required = false) Long induk) {
        KodJenis j = KodJenis.fromSlug(jenis);
        KodJenis a = KodJenis.fromSlug(ancestor);
        if (!j.getRantai().contains(a)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bukan induk bagi jenis ini");
        return service.pilihan(a, induk).stream()
                .map(e -> new PilihanDto(e.getId(), e.getKod(), e.getKeterangan())).toList();
    }

    @PostMapping
    public String save(@PathVariable String jenis, @Valid @ModelAttribute("form") KodForm form,
                       BindingResult br, Model m, RedirectAttributes ra) {
        KodJenis j = KodJenis.fromSlug(jenis);
        if (form.getKod() != null && service.kodTaken(j, form.getKod(), form.getId())) {
            br.rejectValue("kod", "dup", "Kod sudah digunakan");
        }
        if (j.isBerinduk()) {
            if (form.getIdInduk() == null) {
                br.rejectValue("idInduk", "req", "Sila pilih " + j.getIndukJenis().getLabel());
            } else {
                try {
                    service.get(j.getIndukJenis(), form.getIdInduk());
                } catch (IllegalArgumentException ex) {
                    br.rejectValue("idInduk", "tidakwujud", j.getIndukJenis().getLabel() + " tidak sah");
                }
            }
        }
        if (br.hasErrors()) {
            sediakanDropdown(j, form.getIdInduk(), m);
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
            ra.addFlashAttribute("err", "Rekod tidak boleh dipadam kerana masih digunakan (cth. mempunyai anak dalam hierarki).");
        }
        return "redirect:/admin/kod/" + j.getSlug();
    }
}
