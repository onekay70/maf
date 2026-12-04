package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.service.PenggunaService;
import com.example.myapp.web.PenggunaForm;

@RestController
@RequestMapping("/api/v1/pengguna")
@Tag(name = "Pengguna", description = "CRUD pengguna")
@SecurityRequirement(name = "bearerAuth")
public class PenggunaApiController {

    public record PenggunaReq(
            @NotBlank @Size(max = 30) String noPengenalan,
            @NotBlank @Email String emel,
            @NotBlank @Size(max = 150) String nama,
            @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$") String noTelefon,
            @Size(min = 8, max = 100) String kataLaluan,
            Boolean aktif) {}

    public record PenggunaRes(Long id, String noPengenalan, String emel, String nama, String noTelefon,
                              boolean aktif, AuditView audit) {}

    private final PenggunaService service;
    private final PenggunaRepository repo;

    public PenggunaApiController(PenggunaService service, PenggunaRepository repo) {
        this.service = service;
        this.repo = repo;
    }

    private PenggunaRes res(Pengguna p) {
        return new PenggunaRes(p.getId(), p.getNoPengenalan(), p.getEmel(), p.getNama(), p.getNoTelefon(),
                p.isAktif(), AuditView.of(p));
    }

    private PenggunaForm form(Long id, PenggunaReq r) {
        PenggunaForm f = new PenggunaForm();
        f.setId(id);
        f.setNoPengenalan(r.noPengenalan());
        f.setEmel(r.emel());
        f.setNama(r.nama());
        f.setNoTelefon(r.noTelefon());
        f.setKataLaluan(r.kataLaluan());
        f.setAktif(r.aktif() == null || r.aktif());
        return f;
    }

    @Operation(summary = "Senarai pengguna (carian + halaman)")
    @GetMapping
    public PageDto<PenggunaRes> list(@RequestParam(defaultValue = "") String q,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "10") int size) {
        return PageDto.of(service.search(q, ApiUtil.pageable(page, size)), this::res);
    }

    @Operation(summary = "Dapatkan satu pengguna")
    @GetMapping("/{id}")
    public PenggunaRes get(@PathVariable Long id) { return res(service.get(id)); }

    @Operation(summary = "Cipta pengguna")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PenggunaRes create(@Valid @RequestBody PenggunaReq r) {
        if (ApiUtil.blank(r.kataLaluan())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "kataLaluan wajib");
        if (service.noTaken(r.noPengenalan(), null)) throw new ResponseStatusException(HttpStatus.CONFLICT, "No. pengenalan sudah digunakan");
        service.save(form(null, r));
        return res(repo.findByNoPengenalan(r.noPengenalan()).orElseThrow());
    }

    @Operation(summary = "Kemas kini pengguna (kataLaluan kosong = tidak berubah)")
    @PutMapping("/{id}")
    public PenggunaRes update(@PathVariable Long id, @Valid @RequestBody PenggunaReq r) {
        service.get(id);
        if (service.noTaken(r.noPengenalan(), id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "No. pengenalan sudah digunakan");
        service.save(form(id, r));
        return res(service.get(id));
    }

    @Operation(summary = "Padam pengguna")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.get(id);
        service.delete(id);
    }
}
