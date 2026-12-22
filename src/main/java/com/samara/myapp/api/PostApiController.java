package com.samara.myapp.api;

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
import com.samara.myapp.domain.Post;
import com.samara.myapp.repo.PostRepository;
import com.samara.myapp.service.ImejService;
import com.samara.myapp.service.SlugUtil;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/post")
@Tag(name = "Post", description = "CRUD post + muat naik imej")
@SecurityRequirement(name = "bearerAuth")
public class PostApiController {

    public record PostReq(
            @NotBlank @Size(max = 200) String tajuk,
            @Size(max = 200) String slug,
            @Size(max = 500) String ringkasan,
            @NotBlank String kandungan,
            @Size(max = 300) @Pattern(regexp = "^$|^(https?://|/uploads/).+") String imejUrl,
            @Size(max = 100) String penulis,
            LocalDate tarikhTerbit,
            Boolean terbit) {}

    public record PostRes(Long id, String tajuk, String slug, String ringkasan, String kandungan, String imejUrl,
                          String penulis, LocalDate tarikhTerbit, boolean terbit, AuditView audit) {}

    private final PostRepository repo;
    private final ImejService imej;

    public PostApiController(PostRepository repo, ImejService imej) {
        this.repo = repo;
        this.imej = imej;
    }

    private PostRes res(Post e) {
        return new PostRes(e.getId(), e.getTajuk(), e.getSlug(), e.getRingkasan(), e.getKandungan(), e.getImejUrl(),
                e.getPenulis(), e.getTarikhTerbit(), e.isTerbit(), AuditView.of(e));
    }

    private Post find(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Post tidak wujud: " + id));
    }

    private Post apply(Post e, PostReq r) {
        String lama = e.getImejUrl();
        Long idSemasa = e.getId();
        String asas = SlugUtil.slugify(ApiUtil.blank(r.slug()) ? r.tajuk() : r.slug());
        e.setSlug(SlugUtil.unik(asas, s -> repo.findBySlug(s).filter(x -> !x.getId().equals(idSemasa)).isPresent()));
        e.setTajuk(r.tajuk().trim());
        e.setRingkasan(ApiUtil.blank(r.ringkasan()) ? null : r.ringkasan().trim());
        e.setKandungan(r.kandungan());
        e.setImejUrl(ApiUtil.blank(r.imejUrl()) ? null : r.imejUrl().trim());
        e.setPenulis(ApiUtil.blank(r.penulis()) ? null : r.penulis().trim());
        e.setTarikhTerbit(r.tarikhTerbit() == null ? LocalDate.now() : r.tarikhTerbit());
        e.setTerbit(r.terbit() == null || r.terbit());
        Post s = repo.save(e);
        if (lama != null && !lama.equals(s.getImejUrl())) imej.padam(lama);
        return s;
    }

    @Operation(summary = "Senarai post")
    @GetMapping
    public PageDto<PostRes> list(@RequestParam(defaultValue = "") String q,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageable(page, size))
                : repo.findByTajukContainingIgnoreCaseOrPenulisContainingIgnoreCase(q, q, ApiUtil.pageable(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu post")
    @GetMapping("/{id}")
    public PostRes get(@PathVariable Long id) { return res(find(id)); }

    @Operation(summary = "Cipta post (slug dijana daripada tajuk jika kosong)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostRes create(@Valid @RequestBody PostReq r) { return res(apply(new Post(), r)); }

    @Operation(summary = "Kemas kini post")
    @PutMapping("/{id}")
    public PostRes update(@PathVariable Long id, @Valid @RequestBody PostReq r) { return res(apply(find(id), r)); }

    @Operation(summary = "Muat naik gambar (JPG/PNG/GIF/WEBP, maks 5MB)")
    @PostMapping(path = "/{id}/imej", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PostRes muatNaik(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        Post e = find(id);
        String lama = e.getImejUrl();
        String url;
        try {
            url = imej.simpan(file);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        e.setImejUrl(url);
        try {
            repo.save(e);
        } catch (RuntimeException ex) {
            imej.padam(url);
            throw ex;
        }
        imej.padam(lama);
        return res(e);
    }

    @Operation(summary = "Padam post (dan fail gambar tempatan)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Post e = find(id);
        String url = e.getImejUrl();
        repo.delete(e);
        imej.padam(url);
    }
}
