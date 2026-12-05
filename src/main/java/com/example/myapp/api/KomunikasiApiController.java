package com.example.myapp.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.myapp.service.EmelKomunikasiService;
import java.util.List;

@RestController
@RequestMapping("/api/v1/komunikasi")
@Tag(name = "Komunikasi", description = "Hantar emel kepada pengguna, peranan atau alamat tertentu")
@SecurityRequirement(name = "bearerAuth")
public class KomunikasiApiController {

    public record HantarReq(
            @NotBlank @Size(max = 200) String subjek,
            @NotBlank @Size(max = 20000) String kandungan,
            @Pattern(regexp = "^(TEKS|HTML)$") String format,
            List<Long> idPengguna,
            Long idPeranan,
            List<@Email String> alamatLain,
            String kodTemplat) {}

    public record PratonRes(String subjek, String html) {}

    private final EmelKomunikasiService emel;

    public KomunikasiApiController(EmelKomunikasiService emel) { this.emel = emel; }

    @Operation(summary = "Hantar emel (gabungan penerima: pengguna, semua pengguna dalam satu peranan, alamat lain)")
    @PostMapping("/hantar")
    public EmelKomunikasiService.Ringkasan hantar(@Valid @RequestBody HantarReq r) {
        String alamat = r.alamatLain() == null ? null : String.join("\n", r.alamatLain());
        var k = emel.kumpul(r.idPengguna(), r.idPeranan(), alamat);
        if (!k.tidakSah().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alamat emel tidak sah: " + String.join(", ", k.tidakSah()));
        if (k.penerima().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tiada penerima yang sah");
        if (k.penerima().size() > emel.hadPenerima())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Melebihi had " + emel.hadPenerima() + " penerima");
        return emel.hantar(k.penerima(), r.subjek(), r.kandungan(), r.format() == null ? "TEKS" : r.format(), r.kodTemplat());
    }

    @Operation(summary = "Pratonton emel dengan data contoh")
    @PostMapping("/pratonton")
    public PratonRes pratonton(@Valid @RequestBody HantarReq r) {
        var p = emel.pratonton(r.subjek(), r.kandungan(), r.format() == null ? "TEKS" : r.format());
        return new PratonRes(p.subjek(), p.html());
    }
}
