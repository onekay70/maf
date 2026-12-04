package com.example.myapp.api;

import com.example.myapp.audit.AuditTrailService;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.service.EmelService;
import com.example.myapp.service.JwtService;
import com.example.myapp.service.OtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Log masuk API (JWT) dengan MFA OTP emel")
public class AuthApiController {

    public record LoginReq(@NotBlank String username, @NotBlank String password) {}
    public record OtpReq(@NotBlank String rujukan, @NotBlank String otp) {}
    public record LoginRes(boolean mfaRequired, String rujukan, Integer otpTamatMinit,
                           String accessToken, String tokenType, Long expiresInSaat) {}

    private final AuthenticationManager authManager;
    private final PenggunaRepository penggunaRepo;
    private final OtpService otpService;
    private final EmelService emelService;
    private final JwtService jwtService;
    private final AuditTrailService audit;

    @Value("${app.mfa.enabled:true}") private boolean mfaEnabled;

    public AuthApiController(AuthenticationManager authManager, PenggunaRepository penggunaRepo,
                             OtpService otpService, EmelService emelService,
                             JwtService jwtService, AuditTrailService audit) {
        this.authManager = authManager;
        this.penggunaRepo = penggunaRepo;
        this.otpService = otpService;
        this.emelService = emelService;
        this.jwtService = jwtService;
        this.audit = audit;
    }

    @Operation(summary = "Langkah 1: sahkan kata laluan",
            description = "Jika MFA aktif, OTP dihantar ke emel dan 'rujukan' dipulangkan. Jika tidak, JWT terus dipulangkan.")
    @PostMapping("/login")
    public LoginRes login(@Valid @RequestBody LoginReq r) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(r.username(), r.password()));
        var pengguna = penggunaRepo.findByNoPengenalan(r.username()).orElseThrow();
        if (!mfaEnabled) return beriToken(pengguna.getNoPengenalan());

        if (pengguna.getEmel() == null || pengguna.getEmel().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akaun tiada emel untuk MFA");
        }
        var otp = otpService.jana(pengguna);
        emelService.hantarOtp(pengguna, otp.kod(), otp.minit());
        return new LoginRes(true, otp.rujukan(), otp.minit(), null, null, null);
    }

    @Operation(summary = "Langkah 2: sahkan OTP dan terima JWT")
    @PostMapping("/verify-otp")
    public LoginRes verifyOtp(@Valid @RequestBody OtpReq r) {
        var hasil = otpService.sahkan(r.rujukan(), r.otp());
        return switch (hasil.status()) {
            case BERJAYA -> beriToken(hasil.pengguna().getNoPengenalan());
            case SALAH -> throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "OTP salah");
            case TAMAT -> throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "OTP tamat tempoh atau terlalu banyak percubaan");
        };
    }

    private LoginRes beriToken(String noPengenalan) {
        var t = jwtService.keluarkan(noPengenalan);
        audit.catatSebagai(noPengenalan, "LOGIN_API_BERJAYA", null, null, null);
        return new LoginRes(false, null, null, t.accessToken(), "Bearer", t.expiresInSaat());
    }
}
