package com.example.myapp.repo;

import com.example.myapp.domain.PenggunaPeranan;
import com.example.myapp.domain.Pengguna;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PenggunaPerananRepository extends JpaRepository<PenggunaPeranan, Long> {
    List<PenggunaPeranan> findByPenggunaId(Long penggunaId);
    Optional<PenggunaPeranan> findByPenggunaIdAndPerananId(Long penggunaId, Long perananId);
    long countByPerananId(Long perananId);
    void deleteByPenggunaId(Long penggunaId);
    Page<PenggunaPeranan> findByPenggunaNoPengenalanContainingIgnoreCaseOrPenggunaNamaContainingIgnoreCaseOrPerananKodContainingIgnoreCase(
            String a, String b, String c, Pageable p);

    /** Kod peranan semasa bagi pengguna AKTIF (kosong jika akaun tidak aktif). */
    @Query("select pp.peranan.kod from PenggunaPeranan pp "
            + "where pp.pengguna.noPengenalan = :no and pp.pengguna.aktif = true order by pp.peranan.kod")
    List<String> kodPerananAktif(@Param("no") String noPengenalan);

    /** Pengguna aktif yang mempunyai peranan tertentu (untuk hantar emel kumpulan). */
    @Query("select pp.pengguna from PenggunaPeranan pp where pp.peranan.id = :id and pp.pengguna.aktif = true")
    List<Pengguna> penggunaAktifByPeranan(@Param("id") Long idPeranan);
}
