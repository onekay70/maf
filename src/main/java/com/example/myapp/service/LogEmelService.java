package com.example.myapp.service;

import com.example.myapp.domain.LogEmel;
import com.example.myapp.repo.LogEmelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LogEmelService {
    private final LogEmelRepository repo;

    public LogEmelService(LogEmelRepository repo) { this.repo = repo; }

    /** Transaksi berasingan: log kekal walaupun transaksi pemanggil di-rollback. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void catat(String kepada, String subjek, String jenis, String status, String ralat, String pengguna) {
        LogEmel l = new LogEmel();
        l.setKepada(kepada == null ? "-" : kepada);
        l.setSubjek(subjek);
        l.setJenis(jenis);
        l.setStatus(status);
        l.setRalat(ralat);
        l.setPengguna(pengguna);
        repo.save(l);
    }
}
