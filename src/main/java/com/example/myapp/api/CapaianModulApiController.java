package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.CapaianModul;
import com.example.myapp.repo.CapaianModulRepository;
import com.example.myapp.repo.ModulRepository;
import com.example.myapp.repo.PerananRepository;

@RestController
@RequestMapping("/api/v1/capaian-modul")
@Tag(name = "Capaian Modul", description = "CRUD capaian modul mengikut peranan")
@SecurityRequirement(name = "bearerAuth")
public class CapaianModulApiController {

    public record CapaianReq(@NotNull Long idModul, @NotNull Long idPeranan, Integer susunan) {}
    public record CapaianRes(Long id, Long idModul, String kodModul, Long idPeranan, String kodPeranan,
                             Integer susunan, AuditView audit) {}

    private final CapaianModulRepository repo;
    private final ModulRepository modulRepo;
    private final PerananRepository perananRepo;

    public CapaianModulApiController(CapaianModulRepository repo, ModulRepository modulRepo, PerananRepository perananRepo) {
        this.repo = repo;
        this.modulRepo = modulRepo;
        this.perananRepo = perananRepo;
    }

    private CapaianRes res(CapaianModul e) {
        return new CapaianRes(e.getId(), e.getModul().getId(), e.getModul().getKod(),
                e.getPeranan().getId(), e.getPeranan().getKod(), e.getSusunan(), AuditView.of(e));
    }

    private CapaianModul find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Capaian tidak wujud: " + id));
    }

    private CapaianModul apply(CapaianModul e, CapaianReq r) {
        if (repo.findByModulIdAndPerananId(r.idModul(), r.idPeranan()).filter(x -> !x.getId().equals(e.getId())).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Capaian untuk modul dan peranan ini sudah wujud");
        e.setModul(modulRepo.findById(r.idModul()).orElseThrow(() -> new IllegalArgumentException("Modul tidak wujud: " + r.idModul())));
        e.setPeranan(perananRepo.findById(r.idPeranan()).orElseThrow(() -> new IllegalArgumentException("Peranan tidak wujud: " + r.idPeranan())));
        e.setSusunan(r.susunan());
        return repo.save(e);
    }

    @Operation(summary = "Senarai capaian modul")
    @GetMapping
    public PageDto<CapaianRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByModulKodContainingIgnoreCaseOrPerananKodContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu capaian")
    @GetMapping("/{id}")
    public CapaianRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta capaian")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CapaianRes create(@Valid @RequestBody CapaianReq r) { return res(apply(new CapaianModul(), r)); }

    @Operation(summary = "Kemas kini capaian")
    @PutMapping("/{id}")
    public CapaianRes update(@PathVariable Long id, @Valid @RequestBody CapaianReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Padam capaian")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repo.deleteById(id);
        repo.flush();
    }
}
