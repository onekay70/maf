package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.EmelTemplat;
import com.example.myapp.repo.EmelTemplatRepository;

@RestController
@RequestMapping("/api/v1/emel-templat")
@Tag(name = "Templat Emel", description = "CRUD templat emel. Pemegang tempat: {{nama}}, {{noPengenalan}}, {{emel}}, {{tarikh}}")
@SecurityRequirement(name = "bearerAuth")
public class EmelTemplatApiController {

    public record TemplatReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{2,50}$") String kod,
            @NotBlank @Size(max = 100) String nama,
            @NotBlank @Size(max = 200) String subjek,
            @NotBlank @Size(max = 20000) String kandungan,
            @Pattern(regexp = "^(TEKS|HTML)$") String format,
            Boolean aktif) {}

    public record TemplatRes(Long id, String kod, String nama, String subjek, String kandungan,
                             String format, boolean aktif, AuditView audit) {}

    private final EmelTemplatRepository repo;

    public EmelTemplatApiController(EmelTemplatRepository repo) { this.repo = repo; }

    private TemplatRes res(EmelTemplat e) {
        return new TemplatRes(e.getId(), e.getKod(), e.getNama(), e.getSubjek(), e.getKandungan(),
                e.getFormat(), e.isAktif(), AuditView.of(e));
    }

    private EmelTemplat find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Templat tidak wujud: " + id));
    }

    private EmelTemplat apply(EmelTemplat e, TemplatReq r) {
        if (repo.findByKodIgnoreCase(r.kod()).filter(x -> !x.getId().equals(e.getId())).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        e.setKod(r.kod().toUpperCase());
        e.setNama(r.nama().trim());
        e.setSubjek(r.subjek().trim());
        e.setKandungan(r.kandungan());
        e.setFormat(r.format() == null ? "TEKS" : r.format());
        e.setAktif(r.aktif() == null || r.aktif());
        return repo.save(e);
    }

    @Operation(summary = "Senarai templat emel")
    @GetMapping
    public PageDto<TemplatRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByKodContainingIgnoreCaseOrNamaContainingIgnoreCaseOrSubjekContainingIgnoreCase(
                        q, q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu templat")
    @GetMapping("/{id}")
    public TemplatRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta templat")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemplatRes create(@Valid @RequestBody TemplatReq r) { return res(apply(new EmelTemplat(), r)); }

    @Operation(summary = "Kemas kini templat")
    @PutMapping("/{id}")
    public TemplatRes update(@PathVariable Long id, @Valid @RequestBody TemplatReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Padam templat")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
    }
}
