package com.example.myapp.repo;

import com.example.myapp.domain.TemplatEmel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TemplatEmelRepository extends JpaRepository<TemplatEmel, Long> {
    Optional<TemplatEmel> findByKod(String kod);
    List<TemplatEmel> findByAktifTrueOrderByNamaAsc();
    Page<TemplatEmel> findByKodContainingIgnoreCaseOrNamaContainingIgnoreCase(String a, String b, Pageable p);
}
