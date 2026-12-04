package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.Modul;
import com.example.myapp.repo.ModulRepository;

@RestController
@RequestMapping("/api/v1/modul")
@Tag(name = "Modul", description = "CRUD modul / menu")
@SecurityRequirement(name = "bearerAuth")
public class ModulApiController {

    public record ModulReq(@NotBlank @Size(max = 50) String kod, @NotBlank @Size(max = 200) String keterangan,
                           Integer susunan, Long idModul, @Size(max = 200) String url, @Size(max = 50) String ikon) {}
    public record ModulRes(Long id, String kod, String keterangan, Integer susunan, Long idModul,
                           String url, String ikon, AuditView audit) {}

    private final ModulRepository repo;

    public ModulApiController(ModulRepository repo) { this.repo = repo; }

    private ModulRes res(Modul e) {
        return new ModulRes(e.getId(), e.getKod(), e.getKeterangan(), e.getSusunan(),
                e.getParent() == null ? null : e.getParent().getId(), e.getUrl(), e.getIkon(), AuditView.of(e));
    }

    private Modul find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Modul tidak wujud: " + id));
    }

    private Modul apply(Modul e, ModulReq r) {
        if (repo.findByKod(r.kod()).filter(x -> !x.getId().equals(e.getId())).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        if (e.getId() != null && e.getId().equals(r.idModul()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Modul induk tidak boleh diri sendiri");
        e.setKod(r.kod());
        e.setKeterangan(r.keterangan());
        e.setSusunan(r.susunan());
        e.setParent(r.idModul() == null ? null : find(r.idModul()));
        e.setUrl(ApiUtil.blank(r.url()) ? null : r.url().trim());
        e.setIkon(ApiUtil.blank(r.ikon()) ? null : r.ikon().trim());
        return repo.save(e);
    }

    @Operation(summary = "Senarai modul")
    @GetMapping
    public PageDto<ModulRes> list(@RequestParam(defaultValue = "") String q,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu modul")
    @GetMapping("/{id}")
    public ModulRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta modul")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModulRes create(@Valid @RequestBody ModulReq r) { return res(apply(new Modul(), r)); }

    @Operation(summary = "Kemas kini modul")
    @PutMapping("/{id}")
    public ModulRes update(@PathVariable Long id, @Valid @RequestBody ModulReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Padam modul")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
        repo.flush();
    }
}
