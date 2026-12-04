package com.example.myapp.repo;

import com.example.myapp.domain.Pengguna;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PenggunaRepository extends JpaRepository<Pengguna, Long> {
    Optional<Pengguna> findByNoPengenalan(String noPengenalan);
    Optional<Pengguna> findFirstByEmelIgnoreCase(String emel);
    boolean existsByNoPengenalan(String noPengenalan);
    Page<Pengguna> findByNoPengenalanContainingIgnoreCaseOrNamaContainingIgnoreCaseOrEmelContainingIgnoreCase(
            String a, String b, String c, Pageable p);
}
