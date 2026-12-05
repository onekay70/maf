package com.samara.myapp.repo;

import com.samara.myapp.domain.Peranan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PerananRepository extends JpaRepository<Peranan, Long> {
    Optional<Peranan> findByKod(String kod);
    List<Peranan> findByKodIn(Collection<String> kods);
    Page<Peranan> findByKodContainingIgnoreCaseOrKeteranganContainingIgnoreCase(String a, String b, Pageable p);
}
