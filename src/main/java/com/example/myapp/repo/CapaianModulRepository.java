package com.example.myapp.repo;

import com.example.myapp.domain.CapaianModul;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CapaianModulRepository extends JpaRepository<CapaianModul, Long> {
    List<CapaianModul> findByPerananKodIn(Collection<String> kods);
    Optional<CapaianModul> findByModulIdAndPerananId(Long modulId, Long perananId);
    Page<CapaianModul> findByModulKodContainingIgnoreCaseOrPerananKodContainingIgnoreCase(String a, String b, Pageable p);

    /** URL modul yang dibenarkan bagi satu peranan (untuk kawalan akses URL). */
    @Query("select m.url from CapaianModul c join c.modul m where c.peranan.kod = :kod and m.url is not null")
    List<String> urlByPerananKod(@Param("kod") String kod);
}
