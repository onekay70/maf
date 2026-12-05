package com.example.myapp.web;

import com.example.myapp.domain.Peranan;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.EmelTemplatRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.service.EmelKomunikasiService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/komunikasi/hantar")
public class KomunikasiController {
    private static final String BASE = "/admin/komunikasi/hantar";
    private final EmelKomunikasiService emel;
    private final EmelTemplatRepository templatRepo;
    private final PerananRepository perananRepo;
    private final PenggunaRepository penggunaRepo;

    public KomunikasiController(EmelKomunikasiService emel, EmelTemplatRepository templatRepo,
                                PerananRepository perananRepo, PenggunaRepository penggunaRepo) {
        this.emel = emel;
        this.templatRepo = templatRepo;
        this.perananRepo = perananRepo;
        this.penggunaRepo = penggunaRepo;
    }

    private void siap(Model m) {
        List<Pengguna> pengguna = penggunaRepo.findAll(PageRequest.of(0, 1000, Sort.by("nama"))).getContent().stream()
                .filter(p -> p.isAktif() && p.getEmel() != null && !p.getEmel().isBlank()).toList();
        List<Peranan> peranan = perananRepo.findAll(Sort.by("kod"));
        m.addAttribute("base", BASE);
        m.addAttribute("templatList", templatRepo.findByAktifTrueOrderByNamaAsc());
        m.addAttribute("perananList", peranan);
        m.addAttribute("penggunaList", pengguna);
        m.addAttribute("pemegang", EmelKomunikasiService.pemegangPaparan());
        m.addAttribute("had", emel.hadPenerima());
    }

    @GetMapping
    public String halaman(Model m) {
        m.addAttribute("form", new HantarEmelForm());
        siap(m);
        return "komunikasi/hantar";
    }

    @PostMapping
    public String hantar(@Valid @ModelAttribute("form") HantarEmelForm form, BindingResult br,
                         Model m, RedirectAttributes ra) {
        var kumpulan = emel.kumpul(form.getIdPengguna(), form.getIdPeranan(), form.getAlamatLain());
        if (!kumpulan.tidakSah().isEmpty()) {
            br.reject("alamat", "Alamat emel tidak sah: " + String.join(", ", kumpulan.tidakSah()));
        }
        if (kumpulan.penerima().isEmpty()) {
            br.reject("penerima", "Pilih sekurang-kurangnya seorang penerima (pengguna, peranan atau alamat emel).");
        } else if (kumpulan.penerima().size() > emel.hadPenerima()) {
            br.reject("had", "Terlalu ramai penerima (" + kumpulan.penerima().size()
                    + "). Had sekali hantar ialah " + emel.hadPenerima() + ".");
        }
        if (br.hasErrors()) {
            siap(m);
            return "komunikasi/hantar";
        }
        var r = emel.hantar(kumpulan.penerima(), form.getSubjek(), form.getKandungan(), form.getFormat(), form.getKodTemplat());
        ra.addFlashAttribute("msg", "Selesai: " + r.berjaya() + " berjaya, " + r.gagal() + " gagal, "
                + r.dilangkau() + " dilangkau (jumlah " + r.jumlah() + " penerima). Lihat menu Log Emel.");
        if (r.gagal() > 0) {
            ra.addFlashAttribute("err", "Sebahagian gagal dihantar: " + String.join(" | ", r.ralat()));
        }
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
