package com.example.myapp.generator;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.generator.PenjanaService.Konfigurasi;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Skrin admin penjana CRUD. Menghasilkan ZIP untuk disalin ke projek (tidak boleh dimuat semasa aplikasi berjalan). */
@Controller
@RequestMapping("/admin/penjana")
public class PenjanaController {
    private final PenjanaService service;
    private final AuditTrailService audit;

    public PenjanaController(PenjanaService service, AuditTrailService audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping
    public String senarai(@RequestParam(defaultValue = "") String q, Model m) {
        String f = q.trim().toLowerCase();
        m.addAttribute("jadual", service.senaraiJadual().stream()
                .filter(j -> f.isEmpty() || j.nama().contains(f)).toList());
        m.addAttribute("q", q);
        return "penjana/list";
    }

    @GetMapping("/{jadual}")
    public String konfigurasi(@PathVariable String jadual, Model m) {
        if (!jadual.matches("[a-z0-9_]+")) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try {
            m.addAttribute("cfg", service.bina(jadual));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        m.addAttribute("jenisList", List.of("text", "textarea", "number", "date", "datetime-local", "check"));
        return "penjana/konfigurasi";
    }

    @PostMapping("/jana")
    public ResponseEntity<byte[]> jana(@ModelAttribute Konfigurasi cfg) {
        if (cfg.getJadual() == null || !cfg.getJadual().matches("[a-z0-9_]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jadual tidak sah");
        }
        try {
            byte[] zip = service.jana(cfg);
            audit.catat("JANA_CRUD", cfg.getJadual(), null, "Entiti " + cfg.getEntiti() + ", laluan /admin/" + cfg.getLaluan());
            String nama = "crud-" + cfg.getLaluan() + ".zip";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nama).build().toString())
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(zip);
        } catch (IllegalArgumentException e) {
            String lokasi = "/admin/penjana/" + cfg.getJadual() + "?ralat=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
            return ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, lokasi).build();
        }
    }
}
