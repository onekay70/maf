package com.example.myapp.repo;

import com.example.myapp.domain.Modul;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ModulRepository extends JpaRepository<Modul, Long> {
    Optional<Modul> findByKod(String kod);
    Page<Modul> findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(String a, String b, Pageable p);
}
