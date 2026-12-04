package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.LogEmel;
import com.example.myapp.repo.LogEmelRepository;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/log-emel")
@Tag(name = "Log Emel", description = "Baca sahaja (setiap emel keluar direkod)")
@SecurityRequirement(name = "bearerAuth")
public class LogEmelApiController {

    public record LogEmelRes(Long id, LocalDateTime tarikh, String kepada, String subjek, String jenis,
                             String status, String ralat, String pengguna) {}

    private final LogEmelRepository repo;

    public LogEmelApiController(LogEmelRepository repo) { this.repo = repo; }

    private LogEmelRes res(LogEmel e) {
        return new LogEmelRes(e.getId(), e.getTarikh(), e.getKepada(), e.getSubjek(), e.getJenis(),
                e.getStatus(), e.getRalat(), e.getPengguna());
    }

    @Operation(summary = "Senarai log emel (terkini dahulu)")
    @GetMapping
    public PageDto<LogEmelRes> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageableDesc(page, size))
                : repo.findByKepadaContainingIgnoreCaseOrSubjekContainingIgnoreCaseOrJenisContainingIgnoreCase(
                        q, q, q, ApiUtil.pageableDesc(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu log emel")
    @GetMapping("/{id}")
    public LogEmelRes get(@PathVariable Long id) {
        return res(repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Rekod tidak wujud: " + id)));
    }
}
