package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.Peranan;
import com.example.myapp.repo.PerananRepository;

@RestController
@RequestMapping("/api/v1/peranan")
@Tag(name = "Peranan", description = "CRUD peranan")
@SecurityRequirement(name = "bearerAuth")
public class PerananApiController {

    public record PerananReq(@NotBlank @Size(max = 50) String kod, @NotBlank @Size(max = 200) String keterangan) {}
    public record PerananRes(Long id, String kod, String keterangan, AuditView audit) {}

    private final PerananRepository repo;

    public PerananApiController(PerananRepository repo) { this.repo = repo; }

    private PerananRes res(Peranan e) { return new PerananRes(e.getId(), e.getKod(), e.getKeterangan(), AuditView.of(e)); }

    private Peranan find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Peranan tidak wujud: " + id));
    }

    @Operation(summary = "Senarai peranan")
    @GetMapping
    public PageDto<PerananRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu peranan")
    @GetMapping("/{id}")
    public PerananRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta peranan")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PerananRes create(@Valid @RequestBody PerananReq r) {
        if (repo.findByKod(r.kod()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        Peranan e = new Peranan();
        e.setKod(r.kod());
        e.setKeterangan(r.keterangan());
        return res(repo.save(e));
    }

    @Operation(summary = "Kemas kini peranan")
    @PutMapping("/{id}")
    public PerananRes update(@PathVariable Long id, @Valid @RequestBody PerananReq r) {
        Peranan e = find(id);
        if (repo.findByKod(r.kod()).filter(x -> !x.getId().equals(id)).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        e.setKod(r.kod());
        e.setKeterangan(r.keterangan());
        return res(repo.save(e));
    }

    @Operation(summary = "Padam peranan")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
        repo.flush();
    }
}
