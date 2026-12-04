package com.example.myapp.repo;

import com.example.myapp.domain.CapaianModul;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CapaianModulRepository extends JpaRepository<CapaianModul, Long> {
    List<CapaianModul> findByPerananKodIn(Collection<String> kods);
    Optional<CapaianModul> findByModulIdAndPerananId(Long modulId, Long perananId);
    Page<CapaianModul> findByModulKodContainingIgnoreCaseOrPerananKodContainingIgnoreCase(String a, String b, Pageable p);
}
