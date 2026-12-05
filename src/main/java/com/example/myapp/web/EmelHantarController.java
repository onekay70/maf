package com.example.myapp.web;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.repo.TemplatEmelRepository;
import com.example.myapp.service.EmelPukalService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/emel")
public class EmelHantarController {
    private final TemplatEmelRepository templatRepo;
    private final PerananRepository perananRepo;
    private final EmelPukalService pukal;
    private final AuditTrailService audit;

    public EmelHantarController(TemplatEmelRepository templatRepo, PerananRepository perananRepo,
                                EmelPukalService pukal, AuditTrailService audit) {
        this.templatRepo = templatRepo;
        this.perananRepo = perananRepo;
        this.pukal = pukal;
        this.audit = audit;
    }

    private void pilihan(Model m) {
        m.addAttribute("templatList", templatRepo.findByAktifTrueOrderByNamaAsc());
        m.addAttribute("perananList", perananRepo.findAll());
        m.addAttribute("maks", EmelPukalService.MAKS_PENERIMA);
    }

    @GetMapping
    public String borang(Model m) {
        m.addAttribute("form", new EmelHantarForm());
        pilihan(m);
        return "admin/emel-hantar";
    }

    @PostMapping("/hantar")
    public String hantar(@Valid @ModelAttribute("form") EmelHantarForm form, BindingResult br,
                         Authentication auth, Model m, RedirectAttributes ra) {
        var penerima = pukal.kumpulPenerima(form);
        if (penerima.isEmpty()) br.reject("penerima", "Tiada penerima sah. Isi alamat emel atau pilih kumpulan.");
        if (penerima.size() > EmelPukalService.MAKS_PENERIMA) {
            br.reject("penerima", "Terlalu ramai penerima (" + penerima.size() + "). Maksimum "
                    + EmelPukalService.MAKS_PENERIMA + " setiap penghantaran.");
        }
        if (br.hasErrors()) {
            pilihan(m);
            return "admin/emel-hantar";
        }
        var h = pukal.hantar(form, penerima, auth.getName());
        audit.catat("HANTAR_EMEL", "Emel", null,
                "Subjek: " + form.getSubjek() + "\nPenerima: " + h.jumlah() + " (berjaya " + h.berjaya() + ", gagal " + h.gagal() + ", dilangkau " + h.dilangkau() + ")");
        String ringkas = "Emel diproses untuk " + h.jumlah() + " penerima: " + h.berjaya() + " berjaya";
        if (h.gagal() > 0) ringkas += ", " + h.gagal() + " gagal";
        if (h.dilangkau() > 0) ringkas += ", " + h.dilangkau() + " dilangkau (emel dimatikan)";
        ra.addFlashAttribute(h.gagal() > 0 ? "err" : "msg", ringkas + ". Butiran dalam Log Emel.");
        return "redirect:/admin/emel";
    }
}
