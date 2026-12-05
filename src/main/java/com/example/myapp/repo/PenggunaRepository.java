package com.example.myapp.repo;

import com.example.myapp.domain.Pengguna;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PenggunaRepository extends JpaRepository<Pengguna, Long> {
    Optional<Pengguna> findByNoPengenalan(String noPengenalan);
    Optional<Pengguna> findFirstByEmelIgnoreCase(String emel);
    boolean existsByNoPengenalan(String noPengenalan);
    Page<Pengguna> findByNoPengenalanContainingIgnoreCaseOrNamaContainingIgnoreCaseOrEmelContainingIgnoreCase(
            String a, String b, String c, Pageable p);

    /** Pengguna aktif BUKAN pentadbir, untuk skrin sokongan. */
    @Query("""
            select p from Pengguna p
            where p.aktif = true
              and not exists (select 1 from PenggunaPeranan pp where pp.pengguna = p and pp.peranan.kod = 'ADMIN')
              and (:q = '' or lower(p.noPengenalan) like lower(concat('%', :q, '%'))
                           or lower(p.nama) like lower(concat('%', :q, '%'))
                           or lower(p.emel) like lower(concat('%', :q, '%')))
            """)
    Page<Pengguna> cariUntukSokongan(@Param("q") String q, Pageable pageable);
}
