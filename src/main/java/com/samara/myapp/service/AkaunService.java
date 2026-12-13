package com.samara.myapp.service;

import com.samara.myapp.domain.*;
import com.samara.myapp.repo.*;
import com.samara.myapp.web.RegisterForm;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class AkaunService {
    private static final String PERANAN_DEFAULT = "PENGGUNA";

    private final PenggunaRepository penggunaRepo;
    private final PerananRepository perananRepo;
    private final PenggunaPerananRepository ppRepo;
    private final ResetTokenRepository tokenRepo;
    private final PasswordEncoder encoder;

    public AkaunService(PenggunaRepository penggunaRepo, PerananRepository perananRepo,
                        PenggunaPerananRepository ppRepo, ResetTokenRepository tokenRepo,
                        PasswordEncoder encoder) {
        this.penggunaRepo = penggunaRepo;
        this.perananRepo = perananRepo;
        this.ppRepo = ppRepo;
        this.tokenRepo = tokenRepo;
        this.encoder = encoder;
    }

    /** Daftar akaun (TIDAK aktif sehingga emel disahkan). Pemanggil menghantar emel aktivasi. */
    public TokenInfo daftar(RegisterForm f) {
        Pengguna p = new Pengguna();
        p.setNoPengenalan(f.getNoPengenalan().trim());
        p.setEmel(f.getEmel().trim());
        p.setNama(f.getNama().trim());
        p.setNoTelefon(f.getNoTelefon());
        p.setKataLaluan(encoder.encode(f.getKataLaluan()));
        p.setAktif(false);
        p = penggunaRepo.save(p);

        Peranan peranan = perananRepo.findByKod(PERANAN_DEFAULT)
                .orElseThrow(() -> new IllegalStateException("Peranan " + PERANAN_DEFAULT + " tidak wujud"));
        PenggunaPeranan pp = new PenggunaPeranan();
        pp.setPengguna(p);
        pp.setPeranan(peranan);
        ppRepo.save(pp);

        return new TokenInfo(p, buatToken(p, ResetToken.AKTIVASI, 24 * 60));
    }

    public boolean aktifkan(String token) {
        Optional<ResetToken> opt = tokenRepo.findByTokenAndJenis(token, ResetToken.AKTIVASI).filter(this::sah);
        if (opt.isEmpty()) return false;
        ResetToken t = opt.get();
        Pengguna p = t.getPengguna();
        p.setAktif(true);
        penggunaRepo.save(p);
        t.setDigunakan(true);
        tokenRepo.save(t);
        return true;
    }

    /** Kosong jika pengguna tidak wujud / tidak aktif (pemanggil tidak dedahkan perbezaan). */
    public Optional<TokenInfo> mintaReset(String id) {
        return penggunaRepo.findByNoPengenalan(id)
                .or(() -> penggunaRepo.findFirstByEmelIgnoreCase(id))
                .filter(Pengguna::isAktif)
                .map(p -> new TokenInfo(p, buatToken(p, ResetToken.RESET, 30)));
    }

    @Transactional(readOnly = true)
    public boolean tokenSah(String token) {
        return tokenRepo.findByTokenAndJenis(token, ResetToken.RESET).filter(this::sah).isPresent();
    }

    public boolean resetKataLaluan(String token, String kataLaluanBaru) {
        Optional<ResetToken> opt = tokenRepo.findByTokenAndJenis(token, ResetToken.RESET).filter(this::sah);
        if (opt.isEmpty()) return false;
        ResetToken t = opt.get();
        Pengguna p = t.getPengguna();
        p.setKataLaluan(encoder.encode(kataLaluanBaru));
        p.setMestiTukarKataLaluan(false);
        penggunaRepo.save(p);
        t.setDigunakan(true);
        tokenRepo.save(t);
        return true;
    }

    // ---------------------------------------------------------------- tukar emel

    /** Cipta token pengesahan untuk emel baharu; emel lama kekal sehingga disahkan. */
    public String mintaTukarEmel(Pengguna p, String emelBaru) {
        ResetToken t = new ResetToken();
        t.setPengguna(p);
        t.setJenis(ResetToken.EMEL);
        t.setEmelBaharu(emelBaru);
        t.setToken(UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        t.setTamatTempoh(LocalDateTime.now().plusMinutes(30));
        tokenRepo.save(t);
        return t.getToken();
    }

    /** @return emel baharu jika token sah dan berjaya ditukar */
    public Optional<String> sahkanEmel(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        Optional<ResetToken> opt = tokenRepo.findByTokenAndJenis(token, ResetToken.EMEL).filter(this::sah);
        if (opt.isEmpty()) return Optional.empty();
        ResetToken t = opt.get();
        Pengguna p = t.getPengguna();
        String emel = t.getEmelBaharu();
        if (emel == null || emel.isBlank()) return Optional.empty();
        if (penggunaRepo.existsByEmelIgnoreCaseAndIdNot(emel, p.getId())) return Optional.empty();
        p.setEmel(emel);
        penggunaRepo.save(p);
        t.setDigunakan(true);
        tokenRepo.save(t);
        return Optional.of(emel);
    }

    private boolean sah(ResetToken t) {
        return !t.isDigunakan() && t.getTamatTempoh().isAfter(LocalDateTime.now());
    }

    private String buatToken(Pengguna p, String jenis, int minit) {
        ResetToken t = new ResetToken();
        t.setPengguna(p);
        t.setJenis(jenis);
        t.setToken(UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        t.setTamatTempoh(LocalDateTime.now().plusMinutes(minit));
        tokenRepo.save(t);
        return t.getToken();
    }
}
