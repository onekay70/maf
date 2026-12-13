package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.security.WajibTukarKataLaluanFilter;
import com.samara.myapp.service.AkaunService;
import com.samara.myapp.service.EmelService;
import com.samara.myapp.service.SesiPenggunaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/profil")
public class ProfilController {
    private static final String ENTITI = "PENGGUNA";

    private final PenggunaRepository penggunaRepo;
    private final PasswordEncoder encoder;
    private final AuditTrailService audit;
    private final AkaunService akaun;
    private final EmelService emel;
    private final SesiPenggunaService sesi;

    public ProfilController(PenggunaRepository penggunaRepo, PasswordEncoder encoder, AuditTrailService audit,
                            AkaunService akaun, EmelService emel, SesiPenggunaService sesi) {
        this.penggunaRepo = penggunaRepo;
        this.encoder = encoder;
        this.audit = audit;
        this.akaun = akaun;
        this.emel = emel;
        this.sesi = sesi;
    }

    private Pengguna semasa(Authentication auth) {
        return penggunaRepo.findByNoPengenalan(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pengguna tidak dijumpai."));
    }

    private static void isi(ProfilForm f, Pengguna p) {
        f.setNama(p.getNama());
        f.setEmel(p.getEmel());
        f.setTelefon(p.getNoTelefon());
    }

    private void isiModel(Model m, Pengguna p, String tab) {
        ProfilForm f = new ProfilForm();
        isi(f, p);
        m.addAttribute("form", f);
        m.addAttribute("formKata", new TukarKataLaluanForm());
        m.addAttribute("emelSemasa", p.getEmel());
        m.addAttribute("pengguna", p);
        m.addAttribute("tabAktif", tab);
    }

    @GetMapping
    public String halaman(Authentication auth, Model m) {
        isiModel(m, semasa(auth), "profil");
        return "profil/index";
    }

    /** Kandungan modal Profil Saya, dimuatkan melalui htmx daripada menu pengguna. */
    @GetMapping("/modal")
    public String modal(Authentication auth, Model m, HttpServletRequest req) {
        if (!"true".equalsIgnoreCase(req.getHeader("HX-Request"))) {
            return "redirect:/admin/profil";
        }
        isiModel(m, semasa(auth), "profil");
        return "profil/modal";
    }

    @PostMapping
    public String simpan(@Valid @ModelAttribute("form") ProfilForm form, BindingResult br, Authentication auth,
                         Model m, RedirectAttributes ra) {
        Pengguna p = semasa(auth);
        String emelLama = p.getEmel() == null ? "" : p.getEmel().trim();
        String emelBaru = form.getEmel() == null ? "" : form.getEmel().trim();
        boolean tukarEmel = !emelBaru.equalsIgnoreCase(emelLama);

        if (tukarEmel) {
            if (penggunaRepo.existsByEmelIgnoreCaseAndIdNot(emelBaru, p.getId())) {
                br.rejectValue("emel", "dup", "Emel ini sudah digunakan oleh akaun lain.");
            }
            if (form.getKataLaluanSemasa() == null || form.getKataLaluanSemasa().isBlank()
                    || !encoder.matches(form.getKataLaluanSemasa(), p.getKataLaluan())) {
                br.rejectValue("kataLaluanSemasa", "salah",
                        "Masukkan kata laluan semasa untuk menukar emel.");
            }
        }
        if (br.hasErrors()) {
            m.addAttribute("formKata", new TukarKataLaluanForm());
            m.addAttribute("emelSemasa", p.getEmel());
            m.addAttribute("pengguna", p);
            m.addAttribute("tabAktif", "profil");
            return "profil/index";
        }

        p.setNama(form.getNama().trim());
        p.setNoTelefon(form.getTelefon() == null || form.getTelefon().isBlank() ? null : form.getTelefon().trim());
        penggunaRepo.save(p);

        if (tukarEmel) {
            String token = akaun.mintaTukarEmel(p, emelBaru);
            emel.hantarTukarEmel(p, emelBaru, token);
            audit.catatSebagai(auth.getName(), "UBAH_PROFIL", ENTITI, String.valueOf(p.getId()),
                    "Nama/telefon dikemas kini; pengesahan emel baharu dihantar");
            ra.addFlashAttribute("msg", "Maklumat disimpan. Pautan pengesahan telah dihantar ke " + emelBaru
                    + " (sah 30 minit). Emel lama kekal sehingga disahkan.");
            return "redirect:/admin/profil";
        }

        audit.catatSebagai(auth.getName(), "UBAH_PROFIL", ENTITI, String.valueOf(p.getId()), null);
        ra.addFlashAttribute("msg", "Maklumat profil disimpan.");
        return "redirect:/admin/profil";
    }

    @PostMapping("/kata-laluan")
    public String tukarKataLaluan(@Valid @ModelAttribute("formKata") TukarKataLaluanForm form, BindingResult br,
                                  Authentication auth, HttpSession session, Model m, RedirectAttributes ra) {
        Pengguna p = semasa(auth);
        String baharu = form.getKataLaluanBaharu();
        String sahih = form.getSahihKataLaluanBaharu();
        String semasa = form.getKataLaluanSemasa();

        if (baharu != null && !baharu.equals(sahih)) {
            br.rejectValue("sahihKataLaluanBaharu", "padan", "Sahihan kata laluan tidak sepadan.");
        }
        boolean kataSah = semasa != null && encoder.matches(semasa, p.getKataLaluan());
        if (!kataSah) {
            br.rejectValue("kataLaluanSemasa", "salah", "Kata laluan semasa tidak betul.");
        } else if (baharu != null && baharu.equals(semasa)) {
            br.rejectValue("kataLaluanBaharu", "sama", "Kata laluan baharu mesti berbeza daripada semasa.");
        }
        if (br.hasErrors()) {
            ProfilForm f = new ProfilForm();
            isi(f, p);
            m.addAttribute("form", f);
            m.addAttribute("emelSemasa", p.getEmel());
            m.addAttribute("pengguna", p);
            m.addAttribute("tabAktif", "kata");
            return "profil/index";
        }

        p.setKataLaluan(encoder.encode(baharu));
        p.setMestiTukarKataLaluan(false);
        penggunaRepo.save(p);
        WajibTukarKataLaluanFilter.lupakan(session);
        int ditamatkan = sesi.tamatkanSemua(auth.getName(), session);
        audit.catatSebagai(auth.getName(), "TUKAR_KATA_LALUAN", ENTITI, String.valueOf(p.getId()),
                "Sesi lain ditamatkan: " + ditamatkan);
        ra.addFlashAttribute("msg", "Kata laluan berjaya ditukar."
                + (ditamatkan > 0 ? " " + ditamatkan + " sesi lain telah ditamatkan." : ""));
        return "redirect:/admin/profil";
    }
}
