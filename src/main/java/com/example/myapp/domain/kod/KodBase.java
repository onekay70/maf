package com.example.myapp.domain.kod;

import com.example.myapp.domain.Auditable;
import jakarta.persistence.*;

@MappedSuperclass
public abstract class KodBase extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String kod;

    @Column(nullable = false, length = 200)
    private String keterangan;

    private Integer turutan = 0;

    @Column(name = "flag_aktif", nullable = false)
    private boolean flagAktif = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public Integer getTurutan() { return turutan; }
    public void setTurutan(Integer turutan) { this.turutan = turutan; }
    public boolean isFlagAktif() { return flagAktif; }
    public void setFlagAktif(boolean flagAktif) { this.flagAktif = flagAktif; }

    /** Jenis kod berinduk (Daerah, Mukim, Bandar) mengatasi dua kaedah ini. */
    public KodBase getInduk() { return null; }
    public void setInduk(KodBase induk) { /* tiada induk */ }
}
