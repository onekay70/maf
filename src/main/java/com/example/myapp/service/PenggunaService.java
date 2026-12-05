package com.example.myapp.service;

import com.example.myapp.domain.Pengguna;
import com.example.myapp.domain.PenggunaPeranan;
import com.example.myapp.repo.PenggunaPerananRepository;
import com.example.myapp.repo.PenggunaRepository;
import com.example.myapp.repo.PerananRepository;
import com.example.myapp.web.PenggunaForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class PenggunaService {
    private final PenggunaRepository repo;
    private final PenggunaPerananRepository ppRepo;
    private final PerananRepository perananRepo;
    private final PasswordEncoder encoder;

    public PenggunaService(PenggunaRepository repo, PenggunaPerananRepository ppRepo,
                           PerananRepository perananRepo, PasswordEncoder encoder) {
        this.repo = repo;
        this.ppRepo = ppRepo;
        this.perananRepo = perananRepo;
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

    @Transactional(readOnly = true)
    public List<Long> idPeranan(Long idPengguna) {
        return ppRepo.findByPenggunaId(idPengguna).stream().map(pp -> pp.getPeranan().getId()).toList();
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
        p = repo.save(p);
        if (f.getIdPeranan() != null) segerakPeranan(p, f.getIdPeranan());
    }

    /** Selaraskan peranan pengguna dengan senarai dipilih: tambah yang baharu, buang yang tidak dipilih. */
    private void segerakPeranan(Pengguna p, List<Long> dipilihList) {
        Set<Long> dipilih = new HashSet<>(dipilihList);
        List<PenggunaPeranan> sedia = ppRepo.findByPenggunaId(p.getId());
        Set<Long> ada = new HashSet<>();
        for (PenggunaPeranan pp : sedia) {
            Long idPeranan = pp.getPeranan().getId();
            if (dipilih.contains(idPeranan)) ada.add(idPeranan);
            else ppRepo.delete(pp);
        }
        for (Long id : dipilih) {
            if (ada.contains(id)) continue;
            PenggunaPeranan pp = new PenggunaPeranan();
            pp.setPengguna(p);
            pp.setPeranan(perananRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Peranan tidak wujud: " + id)));
            ppRepo.save(pp);
        }
    }

    public void delete(Long id) {
        ppRepo.deleteByPenggunaId(id);
        repo.deleteById(id);
        repo.flush();
    }
}
