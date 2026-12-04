package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class JwtService {
    public record Token(String accessToken, long expiresInSaat) {}

    private final JwtEncoder encoder;
    private final PenggunaRepository penggunaRepo;
    private final PenggunaPerananRepository ppRepo;

    @Value("${app.jwt.expiry-minit:60}") private long expiryMinit;

    public JwtService(JwtEncoder encoder, PenggunaRepository penggunaRepo, PenggunaPerananRepository ppRepo) {
        this.encoder = encoder;
        this.penggunaRepo = penggunaRepo;
        this.ppRepo = ppRepo;
    }

    public Token keluarkan(Pengguna p) {
        List<String> roles = ppRepo.findByPenggunaId(p.getId()).stream()
                .map(pp -> pp.getPeranan().getKod()).toList();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("myapp")
                .subject(p.getNoPengenalan())
                .issuedAt(now)
                .expiresAt(now.plus(expiryMinit, ChronoUnit.MINUTES))
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Token(value, expiryMinit * 60);
    }

    public Token keluarkan(String noPengenalan) {
        return keluarkan(penggunaRepo.findByNoPengenalan(noPengenalan).orElseThrow());
    }
}
