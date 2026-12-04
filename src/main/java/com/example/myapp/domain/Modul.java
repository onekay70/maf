package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "modul")
public class Modul extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String kod;

    @Column(nullable = false, length = 200)
    private String keterangan;

    private Integer susunan;

    /** id_modul = modul induk (null = menu peringkat atas) */
    @ManyToOne
    @JoinColumn(name = "id_modul")
    private Modul parent;

    /** URL halaman. Kosongkan untuk modul kumpulan (ada submenu). */
    @Column(length = 200)
    private String url;

    /** Kelas ikon Bootstrap Icons, contoh: bi bi-people */
    @Column(length = 50)
    private String ikon;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public Integer getSusunan() { return susunan; }
    public void setSusunan(Integer susunan) { this.susunan = susunan; }
    public Modul getParent() { return parent; }
    public void setParent(Modul parent) { this.parent = parent; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getIkon() { return ikon; }
    public void setIkon(String ikon) { this.ikon = ikon; }
}
