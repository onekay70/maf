package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.web.PenggunaForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PenggunaService {
    private final PenggunaRepository repo;
    private final PenggunaPerananRepository ppRepo;
    private final PasswordEncoder encoder;

    public PenggunaService(PenggunaRepository repo, PenggunaPerananRepository ppRepo, PasswordEncoder encoder) {
        this.repo = repo;
        this.ppRepo = ppRepo;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public Page<Pengguna> search(String q, Pageable p) {
        if (q == null || q.isBlank()) return repo.findAll(p);
        return repo.findByNoPengenalanContainingIgnoreCaseOrNamaContainingIgnoreCaseOrEmelContainingIgnoreCase(q, q, q, p);
    }

    @Transactional(readOnly = true)
    public Pengguna get(Long id) {
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Pengguna tidak wujud: " + id));
    }

    @Transactional(readOnly = true)
    public boolean noTaken(String no, Long exceptId) {
        return repo.findByNoPengenalan(no).map(x -> !x.getId().equals(exceptId)).orElse(false);
    }

    public void save(PenggunaForm f) {
        Pengguna p = f.getId() == null ? new Pengguna() : get(f.getId());
        p.setNoPengenalan(f.getNoPengenalan());
        p.setEmel(f.getEmel());
        p.setNama(f.getNama());
        p.setNoTelefon(f.getNoTelefon());
        p.setAktif(f.isAktif());
        if (f.getKataLaluan() != null && !f.getKataLaluan().isBlank()) {
            p.setKataLaluan(encoder.encode(f.getKataLaluan()));
        }
        repo.save(p);
    }

    public void delete(Long id) {
        ppRepo.deleteByPenggunaId(id);
        repo.deleteById(id);
        repo.flush();
    }
}
