package com.example.myapp.api;

import com.example.myapp.domain.TemplatEmel;
import com.example.myapp.repo.TemplatEmelRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/templat-emel")
@Tag(name = "Templat Emel", description = "CRUD templat emel (pemegang tempat: {{nama}}, {{noPengenalan}}, {{emel}}, {{tarikh}})")
@SecurityRequirement(name = "bearerAuth")
public class TemplatEmelApiController {

    public record TemplatReq(
            @NotBlank @Size(max = 50) @Pattern(regexp = "^[A-Z0-9_]+$") String kod,
            @NotBlank @Size(max = 150) String nama,
            @NotBlank @Size(max = 200) String subjek,
            @NotBlank String kandungan,
            Boolean html, Boolean aktif) {}

    public record TemplatRes(Long id, String kod, String nama, String subjek, String kandungan,
                             boolean html, boolean aktif, AuditView audit) {}

    private final TemplatEmelRepository repo;

    public TemplatEmelApiController(TemplatEmelRepository repo) { this.repo = repo; }

    private TemplatRes res(TemplatEmel e) {
        return new TemplatRes(e.getId(), e.getKod(), e.getNama(), e.getSubjek(), e.getKandungan(),
                e.isHtml(), e.isAktif(), AuditView.of(e));
    }

    private TemplatEmel find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Templat tidak wujud: " + id));
    }

    private TemplatEmel apply(TemplatEmel e, TemplatReq r) {
        if (repo.findByKod(r.kod()).filter(x -> !x.getId().equals(e.getId())).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        e.setKod(r.kod());
        e.setNama(r.nama().trim());
        e.setSubjek(r.subjek().trim());
        e.setKandungan(r.kandungan());
        e.setHtml(r.html() == null || r.html());
        e.setAktif(r.aktif() == null || r.aktif());
        return repo.save(e);
    }

    @Operation(summary = "Senarai templat emel")
    @GetMapping
    public PageDto<TemplatRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByKodContainingIgnoreCaseOrNamaContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu templat")
    @GetMapping("/{id}")
    public TemplatRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta templat")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemplatRes create(@Valid @RequestBody TemplatReq r) { return res(apply(new TemplatEmel(), r)); }

    @Operation(summary = "Kemas kini templat")
    @PutMapping("/{id}")
    public TemplatRes update(@PathVariable Long id, @Valid @RequestBody TemplatReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Padam templat")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
        repo.flush();
    }
}
