package com.example.myapp.repo;

import com.example.myapp.domain.PenggunaPeranan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PenggunaPerananRepository extends JpaRepository<PenggunaPeranan, Long> {
    List<PenggunaPeranan> findByPenggunaId(Long penggunaId);
    List<PenggunaPeranan> findByPerananKod(String kod);
    Optional<PenggunaPeranan> findByPenggunaIdAndPerananId(Long penggunaId, Long perananId);
    long countByPerananId(Long perananId);
    void deleteByPenggunaId(Long penggunaId);
    Page<PenggunaPeranan> findByPenggunaNoPengenalanContainingIgnoreCaseOrPenggunaNamaContainingIgnoreCaseOrPerananKodContainingIgnoreCase(
            String a, String b, String c, Pageable p);
}
