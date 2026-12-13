package com.samara.myapp.penjana;

import com.samara.myapp.audit.AuditTrailService;
import com.samara.myapp.service.ActiveRoleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Skrin Penjana CRUD. Hanya peranan aktif ADMIN (walau Capaian Modul dikonfigurasi lain). */
@Controller
@RequestMapping("/admin/penjana")
public class PenjanaController {
    private final PenjanaService svc;
    private final ActiveRoleService activeRole;
    private final AuditTrailService audit;

    public record ImportRes(String jadual, String entiti, List<LajurForm> lajur, List<String> amaran, List<String> ralat) {}
    public record ImportJadualRes(String jadual, String entiti, List<LajurForm> lajur, List<String> amaran, List<String> ralat) {}
    public record PratontonRes(List<String> ralat, List<PenjanaService.GenFail> fail) {}

    public PenjanaController(PenjanaService svc, ActiveRoleService activeRole, AuditTrailService audit) {
        this.svc = svc;
        this.activeRole = activeRole;
        this.audit = audit;
    }

    private void wajibAdmin(Authentication auth, HttpSession session) {
        if (!activeRole.aktif(session, auth).map("ADMIN"::equals).orElse(false)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya pentadbir");
        }
    }

    private void siap(Model m) {
        m.addAttribute("indukList", svc.indukBoleh());
        m.addAttribute("jenisMap", PenjanaService.JENIS);
        m.addAttribute("tulisAktif", svc.tulisAktif());
        m.addAttribute("tulisDimatikan", svc.tulisDimatikan());
        m.addAttribute("projectDir", svc.projectDir());
        m.addAttribute("versiAuto", svc.versiSeterusnya());
    }

    @GetMapping
    public String halaman(Authentication auth, HttpSession session, Model m) {
        wajibAdmin(auth, session);
        GenForm f = new GenForm();
        LajurForm l = new LajurForm();
        l.setNama("nama");
        l.setLabel("Nama");
        l.setPanjang("100");
        l.setWajib(true);
        l.setCari(true);
        f.getLajur().add(l);
        m.addAttribute("form", f);
        siap(m);
        return "penjana/index";
    }

    @PostMapping("/import")
    @ResponseBody
    public ImportRes impor(@RequestParam String ddl, Authentication auth, HttpSession session) {
        wajibAdmin(auth, session);
        DdlParser.Hasil h = DdlParser.parse(ddl);
        String entiti = h.jadual() == null ? null : PenjanaService.pascal(h.jadual());
        return new ImportRes(h.jadual(), entiti, h.lajur(), h.amaran(), h.ralat());
    }

    @PostMapping("/import-jadual")
    @ResponseBody
    public ImportJadualRes importJadual(@RequestParam String jadual, Authentication auth, HttpSession session) {
        wajibAdmin(auth, session);
        PenjanaService.JadualInfo h = svc.importJadual(jadual);
        return new ImportJadualRes(h.jadual(),
                h.jadual() == null || h.jadual().isBlank() ? null : PenjanaService.pascal(h.jadual()),
                h.lajur(), h.amaran(), h.ralat());
    }

    @PostMapping("/pratonton")
    @ResponseBody
    public PratontonRes pratonton(@ModelAttribute GenForm form, Authentication auth, HttpSession session) {
        wajibAdmin(auth, session);
        List<String> ralat = svc.sahkan(form);
        return new PratontonRes(ralat, ralat.isEmpty() ? svc.jana(form) : List.of());
    }

    @PostMapping("/zip")
    public ResponseEntity<byte[]> zip(@ModelAttribute GenForm form, Authentication auth, HttpSession session) {
        wajibAdmin(auth, session);
        List<String> ralat = svc.sahkan(form);
        if (!ralat.isEmpty()) {
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN)
                    .body(String.join("\n", ralat).getBytes(StandardCharsets.UTF_8));
        }
        var fail = svc.jana(form);
        String pkg = PenjanaService.pakej(form.getEntiti().trim());
        audit.catat("JANA_MODUL", null, null, "Entiti " + form.getEntiti() + "; jadual " + form.getJadual()
                + "; mod: ZIP; fail: " + fail.size());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"modul-" + pkg + ".zip\"")
                .body(svc.zip(fail, pkg));
    }

    @PostMapping("/jana")
    public String jana(@ModelAttribute("form") GenForm form, Authentication auth, HttpSession session,
                       Model m, RedirectAttributes ra) {
        wajibAdmin(auth, session);
        List<String> ralat = new java.util.ArrayList<>(svc.sahkan(form));
        if (ralat.isEmpty()) {
            try {
                var fail = svc.jana(form);
                svc.tulis(fail);
                audit.catat("JANA_MODUL", null, null, "Entiti " + form.getEntiti() + "; jadual " + form.getJadual()
                        + "; mod: tulis ke projek; fail: " + fail.size());
                ra.addFlashAttribute("msg", "Modul dijana (" + fail.size() + " fail). MULAKAN SEMULA aplikasi supaya "
                        + "kelas baharu dimuatkan dan migrasi dijalankan.");
                ra.addFlashAttribute("failDijana", fail.stream().map(PenjanaService.GenFail::path).toList());
                return "redirect:/admin/penjana";
            } catch (IllegalStateException | UncheckedIOException ex) {
                ralat.add(ex.getMessage());
            }
        }
        m.addAttribute("ralatPenjana", ralat);
        siap(m);
        return "penjana/index";
    }
}
