package com.samara.myapp.modul.@@PKG@@;

import com.samara.myapp.api.AuditView;
import com.samara.myapp.api.PageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/@@SLUG@@")
@Tag(name = "@@LABEL@@", description = "CRUD @@LABEL@@ (dijana oleh Penjana CRUD)")
@SecurityRequirement(name = "bearerAuth")
public class @@ENTITY@@ApiController {

    public record @@ENTITY@@Req(@@API_REQ_COMPONENTS@@) {}

    public record @@ENTITY@@Res(Long id, @@API_RES_COMPONENTS@@, AuditView audit) {}

    private final @@ENTITY@@Service service;

    public @@ENTITY@@ApiController(@@ENTITY@@Service service) { this.service = service; }

    private @@ENTITY@@Res res(@@ENTITY@@ e) {
        return new @@ENTITY@@Res(e.getId(), @@API_RES_ARGS@@, AuditView.of(e));
    }

    private @@ENTITY@@Form form(Long id, @@ENTITY@@Req r) {
        @@ENTITY@@Form f = new @@ENTITY@@Form();
        f.setId(id);
@@API_FORM_ASSIGN@@
        return f;
    }

    private void semakUnik(Long id, @@ENTITY@@Req r) {
@@API_UNIK_CHECKS@@
    }

    @Operation(summary = "Senarai @@LABEL@@")
    @GetMapping
    public PageDto<@@ENTITY@@Res> list(@RequestParam(defaultValue = "") String q,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        var pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("id"));
        return PageDto.of(service.cari(q, pg), this::res);
    }

    @Operation(summary = "Dapatkan satu @@LABEL@@")
    @GetMapping("/{id}")
    public @@ENTITY@@Res get(@PathVariable Long id) { return res(service.get(id)); }

    @Operation(summary = "Cipta @@LABEL@@")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public @@ENTITY@@Res create(@Valid @RequestBody @@ENTITY@@Req r) {
        semakUnik(null, r);
        return res(service.simpan(form(null, r)));
    }

    @Operation(summary = "Kemas kini @@LABEL@@")
    @PutMapping("/{id}")
    public @@ENTITY@@Res update(@PathVariable Long id, @Valid @RequestBody @@ENTITY@@Req r) {
        service.get(id);
        semakUnik(id, r);
        return res(service.simpan(form(id, r)));
    }

    @Operation(summary = "Padam @@LABEL@@")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.padam(id); }
}
