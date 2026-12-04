package com.example.myapp.service;

import com.example.myapp.domain.Otp;
import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.OtpRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class OtpService {
    public static final int MAKS_CUBAAN = 5;
    public static final int JEDA_HANTAR_SEMULA_SAAT = 60;

    public enum Status { BERJAYA, SALAH, TAMAT }
    public record Dijana(String rujukan, String kod, int minit) {}
    public record Hasil(Status status, Pengguna pengguna) {}

    private final OtpRepository repo;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.mfa.otp-minit:5}") private int minit;

    public OtpService(OtpRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public Dijana jana(Pengguna p) {
        repo.tamatkanSemua(p.getId());
        String kod = String.format("%06d", random.nextInt(1_000_000));
        Otp o = new Otp();
        o.setPengguna(p);
        o.setRujukan(UUID.randomUUID().toString().replace("-", ""));
        o.setKodHash(encoder.encode(kod));
        o.setDicipta(LocalDateTime.now());
        o.setTamatTempoh(LocalDateTime.now().plusMinutes(minit));
        repo.save(o);
        return new Dijana(o.getRujukan(), kod, minit);
    }

    public Hasil sahkan(String rujukan, String kod) {
        Optional<Otp> opt = repo.findByRujukan(rujukan);
        if (opt.isEmpty()) return new Hasil(Status.TAMAT, null);
        Otp o = opt.get();
        if (o.isDigunakan() || o.getTamatTempoh().isBefore(LocalDateTime.now()) || o.getCubaan() >= MAKS_CUBAAN) {
            return new Hasil(Status.TAMAT, null);
        }
        o.setCubaan(o.getCubaan() + 1);
        if (kod != null && encoder.matches(kod.trim(), o.getKodHash())) {
            o.setDigunakan(true);
            return new Hasil(Status.BERJAYA, o.getPengguna());
        }
        return new Hasil(o.getCubaan() >= MAKS_CUBAAN ? Status.TAMAT : Status.SALAH, null);
    }

    @Transactional(readOnly = true)
    public boolean bolehHantarSemula(String rujukan) {
        return repo.findByRujukan(rujukan)
                .map(o -> o.getDicipta().plusSeconds(JEDA_HANTAR_SEMULA_SAAT).isBefore(LocalDateTime.now()))
                .orElse(false);
    }
}
