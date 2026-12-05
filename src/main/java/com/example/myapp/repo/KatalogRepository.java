package com.example.myapp.repo;

import com.example.myapp.domain.Katalog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface KatalogRepository extends JpaRepository<Katalog, Long> {
    List<Katalog> findByAktifTrueOrderByTurutanAscIdAsc();
    List<Katalog> findByAktifTrueAndKategoriOrderByTurutanAscIdAsc(String kategori);
    List<Katalog> findTop6ByAktifTrueOrderByTurutanAscIdAsc();
    Page<Katalog> findByTajukContainingIgnoreCaseOrKategoriContainingIgnoreCase(String a, String b, Pageable p);

    @Query("select distinct k.kategori from Katalog k where k.aktif = true and k.kategori is not null order by k.kategori")
    List<String> kategoriAktif();
}
