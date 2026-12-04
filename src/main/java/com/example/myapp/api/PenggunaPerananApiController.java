package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.PenggunaPeranan;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.repo.PerananRepository;

@RestController
@RequestMapping("/api/v1/peranan-pengguna")
@Tag(name = "Peranan Pengguna", description = "CRUD peranan pengguna")
@SecurityRequirement(name = "bearerAuth")
public class PenggunaPerananApiController {

    public record PenggunaPerananReq(@NotNull Long idPengguna, @NotNull Long idPeranan) {}
    public record PenggunaPerananRes(Long id, Long idPengguna, String noPengenalan, Long idPeranan, String kodPeranan,
                                     AuditView audit) {}

    private final PenggunaPerananRepository repo;
    private final PenggunaRepository penggunaRepo;
    private final PerananRepository perananRepo;

    public PenggunaPerananApiController(PenggunaPerananRepository repo, PenggunaRepository penggunaRepo,
                                        PerananRepository perananRepo) {
        this.repo = repo;
        this.penggunaRepo = penggunaRepo;
        this.perananRepo = perananRepo;
    }

    private PenggunaPerananRes res(PenggunaPeranan e) {
        return new PenggunaPerananRes(e.getId(), e.getPengguna().getId(), e.getPengguna().getNoPengenalan(),
                e.getPeranan().getId(), e.getPeranan().getKod(), AuditView.of(e));
    }

    private PenggunaPeranan find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Rekod tidak wujud: " + id));
    }

    private PenggunaPeranan apply(PenggunaPeranan e, PenggunaPerananReq r) {
        if (repo.findByPenggunaIdAndPerananId(r.idPengguna(), r.idPeranan())
                .filter(x -> !x.getId().equals(e.getId())).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pengguna sudah mempunyai peranan ini");
        e.setPengguna(penggunaRepo.findById(r.idPengguna())
                .orElseThrow(() -> new IllegalArgumentException("Pengguna tidak wujud: " + r.idPengguna())));
        e.setPeranan(perananRepo.findById(r.idPeranan())
                .orElseThrow(() -> new IllegalArgumentException("Peranan tidak wujud: " + r.idPeranan())));
        return repo.save(e);
    }

    @Operation(summary = "Senarai peranan pengguna")
    @GetMapping
    public PageDto<PenggunaPerananRes> list(@RequestParam(defaultValue = "") String q,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByPenggunaNoPengenalanContainingIgnoreCaseOrPenggunaNamaContainingIgnoreCaseOrPerananKodContainingIgnoreCase(
                        q, q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu rekod")
    @GetMapping("/{id}")
    public PenggunaPerananRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Tetapkan peranan kepada pengguna")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PenggunaPerananRes create(@Valid @RequestBody PenggunaPerananReq r) {
        return res(apply(new PenggunaPeranan(), r));
    }

    @Operation(summary = "Kemas kini rekod")
    @PutMapping("/{id}")
    public PenggunaPerananRes update(@PathVariable Long id, @Valid @RequestBody PenggunaPerananReq r) {
        return res(apply(find(id), r));
    }

    @Operation(summary = "Padam rekod")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
        repo.flush();
    }
}
