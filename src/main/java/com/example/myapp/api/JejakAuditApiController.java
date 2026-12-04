package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.domain.JejakAudit;
import com.example.myapp.repo.JejakAuditRepository;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/jejak-audit")
@Tag(name = "Jejak Audit", description = "Baca sahaja (rekod ditulis automatik oleh sistem)")
@SecurityRequirement(name = "bearerAuth")
public class JejakAuditApiController {

    public record JejakAuditRes(Long id, LocalDateTime tarikh, String pengguna, String tindakan, String entiti,
                                String idEntiti, String butiran, String alamatIp) {}

    private final JejakAuditRepository repo;

    public JejakAuditApiController(JejakAuditRepository repo) { this.repo = repo; }

    private JejakAuditRes res(JejakAudit e) {
        return new JejakAuditRes(e.getId(), e.getTarikh(), e.getPengguna(), e.getTindakan(), e.getEntiti(),
                e.getIdEntiti(), e.getButiran(), e.getAlamatIp());
    }

    @Operation(summary = "Senarai jejak audit (terkini dahulu)")
    @GetMapping
    public PageDto<JejakAuditRes> list(@RequestParam(defaultValue = "") String q,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        var p = ApiUtil.blank(q) ? repo.findAll(ApiUtil.pageableDesc(page, size))
                : repo.findByPenggunaContainingIgnoreCaseOrEntitiContainingIgnoreCaseOrTindakanContainingIgnoreCase(
                        q, q, q, ApiUtil.pageableDesc(page, size));
        return PageDto.of(p, this::res);
    }

    @Operation(summary = "Dapatkan satu rekod audit")
    @GetMapping("/{id}")
    public JejakAuditRes get(@PathVariable Long id) {
        return res(repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Rekod tidak wujud: " + id)));
    }
}
