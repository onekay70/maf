package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.kod.KodBase;
import com.example.myapp.domain.kod.KodJenis;
import com.example.myapp.service.KodService;
import com.example.myapp.web.KodForm;
import org.springframework.data.domain.PageRequest;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/kod")
@Tag(name = "Penyelenggaraan Kod", description = "CRUD 14 jenis kod rujukan. Jenis berinduk (daerah, mukim, bandar) memerlukan idInduk.")
@SecurityRequirement(name = "bearerAuth")
public class KodApiController {

    public record KodReq(@NotBlank @Size(max = 50) String kod, @NotBlank @Size(max = 200) String keterangan,
                         @Min(0) Integer turutan, Boolean flagAktif, Long idInduk) {}
    public record KodRes(Long id, String kod, String keterangan, Integer turutan, boolean flagAktif,
                         Long idInduk, AuditView audit) {}
    public record JenisRes(String slug, String label, String indukSlug) {}
    public record PilihanRes(Long id, String kod, String keterangan) {}

    private final KodService service;

    public KodApiController(KodService service) { this.service = service; }

    private KodRes res(KodBase e) {
        return new KodRes(e.getId(), e.getKod(), e.getKeterangan(), e.getTurutan(), e.isFlagAktif(),
                e.getInduk() == null ? null : e.getInduk().getId(), AuditView.of(e));
    }

    private KodForm form(Long id, KodReq r) {
        KodForm f = new KodForm();
        f.setId(id);
        f.setKod(r.kod());
        f.setKeterangan(r.keterangan());
        f.setTurutan(r.turutan() == null ? 0 : r.turutan());
        f.setFlagAktif(r.flagAktif() == null || r.flagAktif());
        f.setIdInduk(r.idInduk());
        return f;
    }

    private void semakInduk(KodJenis j, KodReq r) {
        if (j.isBerinduk() && r.idInduk() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "idInduk wajib (" + j.getIndukJenis().getLabel() + ")");
        }
    }

    @Operation(summary = "Senarai jenis kod dan induknya")
    @GetMapping
    public List<JenisRes> jenis() {
        return Arrays.stream(KodJenis.values())
                .map(j -> new JenisRes(j.getSlug(), j.getLabel(), j.isBerinduk() ? j.getIndukJenis().getSlug() : null))
                .toList();
    }

    @Operation(summary = "Senarai kod bagi satu jenis")
    @GetMapping("/{jenis}")
    public PageDto<KodRes> list(@PathVariable String jenis, @RequestParam(defaultValue = "") String q,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size) {
        var pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageDto.of(service.search(KodJenis.fromSlug(jenis), q, pg), this::res);
    }

    @Operation(summary = "Pilihan aktif untuk dropdown (untuk jenis berinduk, beri induk=ID induk terus)")
    @GetMapping("/{jenis}/pilihan")
    public List<PilihanRes> pilihan(@PathVariable String jenis, @RequestParam(required = false) Long induk) {
        return service.pilihan(KodJenis.fromSlug(jenis), induk).stream()
                .map(e -> new PilihanRes(e.getId(), e.getKod(), e.getKeterangan())).toList();
    }

    @Operation(summary = "Dapatkan satu kod")
    @GetMapping("/{jenis}/{id}")
    public KodRes get(@PathVariable String jenis, @PathVariable Long id) {
        return res(service.get(KodJenis.fromSlug(jenis), id));
    }

    @Operation(summary = "Cipta kod")
    @PostMapping("/{jenis}")
    @ResponseStatus(HttpStatus.CREATED)
    public KodRes create(@PathVariable String jenis, @Valid @RequestBody KodReq r) {
        KodJenis j = KodJenis.fromSlug(jenis);
        semakInduk(j, r);
        if (service.kodTaken(j, r.kod(), null)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        return res(service.save(j, form(null, r)));
    }

    @Operation(summary = "Kemas kini kod")
    @PutMapping("/{jenis}/{id}")
    public KodRes update(@PathVariable String jenis, @PathVariable Long id, @Valid @RequestBody KodReq r) {
        KodJenis j = KodJenis.fromSlug(jenis);
        semakInduk(j, r);
        service.get(j, id);
        if (service.kodTaken(j, r.kod(), id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Kod sudah digunakan");
        return res(service.save(j, form(id, r)));
    }

    @Operation(summary = "Padam kod (gagal 409 jika masih mempunyai anak atau digunakan)")
    @DeleteMapping("/{jenis}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String jenis, @PathVariable Long id) {
        service.delete(KodJenis.fromSlug(jenis), id);
    }
}
