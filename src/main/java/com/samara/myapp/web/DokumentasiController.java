package com.samara.myapp.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Halaman dokumentasi: memaparkan README.md projek dalam layout admin. */
@Controller
@RequestMapping("/admin/dokumentasi")
public class DokumentasiController {

    private final String laluanReadme;

    public DokumentasiController(@Value("${app.dokumentasi.readme:README.md}") String laluanReadme) {
        this.laluanReadme = laluanReadme;
    }

    @GetMapping
    public String halaman() {
        return "dokumentasi/index";
    }

    /** Kandungan mentah README.md (dibaca oleh marked.js pada halaman dokumentasi). */
    @GetMapping("/readme")
    public ResponseEntity<String> readme() throws IOException {
        Path p = Path.of(laluanReadme);
        MediaType teks = new MediaType("text", "plain", StandardCharsets.UTF_8);
        if (!Files.isReadable(p)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(teks)
                    .body("Fail README.md tidak dijumpai pada: " + p.toAbsolutePath());
        }
        return ResponseEntity.ok().contentType(teks).body(Files.readString(p));
    }
}
