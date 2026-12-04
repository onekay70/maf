package com.example.myapp.repo;

import com.example.myapp.domain.JejakAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JejakAuditRepository extends JpaRepository<JejakAudit, Long> {
    Page<JejakAudit> findByPenggunaContainingIgnoreCaseOrEntitiContainingIgnoreCaseOrTindakanContainingIgnoreCase(
            String pengguna, String entiti, String tindakan, Pageable pageable);
}
