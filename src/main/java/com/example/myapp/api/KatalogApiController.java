package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.Katalog;
import com.example.myapp.repo.KatalogRepository;
import com.example.myapp.service.ImejService;

@RestController
@RequestMapping("/api/v1/katalog")
@Tag(name = "Katalog", description = "CRUD katalog gambar + muat naik imej")
@SecurityRequirement(name = "bearerAuth")
public class KatalogApiController {

    public record KatalogReq(
            @NotBlank @Size(max = 150) String tajuk,
            @Size(max = 500) String keterangan,
            @Size(max = 50) String kategori,
            @Size(max = 300) @Pattern(regexp = "^$|^(https?://|/uploads/).+") String imejUrl,
            @Min(0) Integer turutan,
            Boolean aktif) {}

    public record KatalogRes(Long id, String tajuk, String keterangan, String kategori, String imejUrl,
                             Integer turutan, boolean aktif, AuditView audit) {}

    private final KatalogRepository repo;
    private final ImejService imej;

    public KatalogApiController(KatalogRepository repo, ImejService imej) {
        this.repo = repo;
        this.imej = imej;
    }

    private KatalogRes res(Katalog e) {
        return new KatalogRes(e.getId(), e.getTajuk(), e.getKeterangan(), e.getKategori(), e.getImejUrl(),
                e.getTurutan(), e.isAktif(), AuditView.of(e));
    }

    private Katalog find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Katalog tidak wujud: " + id));
    }

    private Katalog apply(Katalog e, KatalogReq r) {
        String lama = e.getImejUrl();
        e.setTajuk(r.tajuk().trim());
        e.setKeterangan(ApiUtil.blank(r.keterangan()) ? null : r.keterangan().trim());
        e.setKategori(ApiUtil.blank(r.kategori()) ? null : r.kategori().trim());
        e.setImejUrl(ApiUtil.blank(r.imejUrl()) ? null : r.imejUrl().trim());
        e.setTurutan(r.turutan() == null ? 0 : r.turutan());
        e.setAktif(r.aktif() == null || r.aktif());
        Katalog s = repo.save(e);
        if (lama != null && !lama.equals(s.getImejUrl())) imej.padam(lama);
        return s;
    }

    @Operation(summary = "Senarai katalog")
    @GetMapping
    public PageDto<KatalogRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByTajukContainingIgnoreCaseOrKategoriContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu katalog")
    @GetMapping("/{id}")
    public KatalogRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta katalog")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KatalogRes create(@Valid @RequestBody KatalogReq r) { return res(apply(new Katalog(), r)); }

    @Operation(summary = "Kemas kini katalog")
    @PutMapping("/{id}")
    public KatalogRes update(@PathVariable Long id, @Valid @RequestBody KatalogReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Muat naik gambar (JPG/PNG/GIF/WEBP, maks 5MB)")
    @PostMapping(path = "/{id}/imej", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public KatalogRes muatNaik(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        Katalog e = find(id);
        String lama = e.getImejUrl();
        String url;
        try {
            url = imej.simpan(file);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        e.setImejUrl(url);
        repo.save(e);
        imej.padam(lama);
        return res(e);
    }

    @Operation(summary = "Padam katalog (dan fail gambar tempatan)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Katalog e = find(id);
        String url = e.getImejUrl();
        repo.delete(e);
        imej.padam(url);
    }
}
