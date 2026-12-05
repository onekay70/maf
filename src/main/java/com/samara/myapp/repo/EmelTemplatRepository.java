package com.samara.myapp.repo;

import com.samara.myapp.domain.EmelTemplat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmelTemplatRepository extends JpaRepository<EmelTemplat, Long> {
    Optional<EmelTemplat> findByKodIgnoreCase(String kod);
    List<EmelTemplat> findByAktifTrueOrderByNamaAsc();
    Page<EmelTemplat> findByKodContainingIgnoreCaseOrNamaContainingIgnoreCaseOrSubjekContainingIgnoreCase(
            String a, String b, String c, Pageable p);
}
