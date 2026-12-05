package com.samara.myapp.repo;

import com.samara.myapp.domain.LogEmel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogEmelRepository extends JpaRepository<LogEmel, Long> {
    Page<LogEmel> findByKepadaContainingIgnoreCaseOrSubjekContainingIgnoreCaseOrJenisContainingIgnoreCase(
            String kepada, String subjek, String jenis, Pageable pageable);
}
