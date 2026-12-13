package com.samara.myapp.web;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.domain.Pengguna;
import com.samara.myapp.repo.PenggunaRepository;
import com.samara.myapp.security.WajibTukarKataLaluanFilter;
import com.samara.myapp.service.SesiPenggunaService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Halaman wajib tukar kata laluan untuk akaun yang masih menggunakan kata laluan lalai. */
@Controller
public class WajibTukarKataLaluanController {
    private static final String ENTITI = "PENGGUNA";

    private final PenggunaRepository penggunaRepo;
    private final PasswordEncoder encoder;
    private final AuditTrailService audit;
    private final SesiPenggunaService sesi;

    public WajibTukarKataLaluanController(PenggunaRepository penggunaRepo, PasswordEncoder encoder,
                                          AuditTrailService audit, SesiPenggunaService sesi) {
        this.penggunaRepo = penggunaRepo;
        this.encoder = encoder;
        this.audit = audit;
        this.sesi = sesi;
    }

    private Pengguna semasa(Authentication auth) {
        return penggunaRepo.findByNoPengenalan(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pengguna tidak dijumpai."));
    }

    @GetMapping(WajibTukarKataLaluanFilter.LALUAN)
    public String halaman(Authentication auth, Model m) {
        if (!semasa(auth).isMestiTukarKataLaluan()) return "redirect:/dashboard";
        m.addAttribute("form", new TukarKataLaluanForm());
        return "auth/wajib-tukar-kata-laluan";
    }

    @PostMapping(WajibTukarKataLaluanFilter.LALUAN)
    public String tukar(@Valid @ModelAttribute("form") TukarKataLaluanForm form, BindingResult br,
                        Authentication auth, HttpSession session, RedirectAttributes ra) {
        Pengguna p = semasa(auth);
        if (!p.isMestiTukarKataLaluan()) return "redirect:/dashboard";

        String baharu = form.getKataLaluanBaharu();
        String semasa = form.getKataLaluanSemasa();

        if (baharu != null && !baharu.equals(form.getSahihKataLaluanBaharu())) {
            br.rejectValue("sahihKataLaluanBaharu", "padan", "Sahihan kata laluan tidak sepadan.");
        }
        if (semasa == null || !encoder.matches(semasa, p.getKataLaluan())) {
            br.rejectValue("kataLaluanSemasa", "salah", "Kata laluan semasa tidak betul.");
        } else if (baharu != null && baharu.equals(semasa)) {
            br.rejectValue("kataLaluanBaharu", "sama", "Kata laluan baharu mesti berbeza daripada semasa.");
        }
        if (br.hasErrors()) {
            return "auth/wajib-tukar-kata-laluan";
        }

        p.setKataLaluan(encoder.encode(baharu));
        p.setMestiTukarKataLaluan(false);
        penggunaRepo.save(p);
        WajibTukarKataLaluanFilter.lupakan(session);
        int ditamatkan = sesi.tamatkanSemua(auth.getName(), session);
        audit.catatSebagai(auth.getName(), "TUKAR_KATA_LALUAN", ENTITI, String.valueOf(p.getId()),
                "Kata laluan lalai ditukar; sesi lain ditamatkan: " + ditamatkan);
        ra.addFlashAttribute("msg", "Kata laluan berjaya ditukar."
                + (ditamatkan > 0 ? " " + ditamatkan + " sesi lain telah ditamatkan." : ""));
        return "redirect:/dashboard";
    }
}
