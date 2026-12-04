package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "katalog")
public class Katalog extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String tajuk;

    @Column(length = 500)
    private String keterangan;

    @Column(length = 50)
    private String kategori;

    @Column(name = "imej_url", length = 300)
    private String imejUrl;

    private Integer turutan;

    @Column(nullable = false)
    private boolean aktif = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTajuk() { return tajuk; }
    public void setTajuk(String tajuk) { this.tajuk = tajuk; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public String getImejUrl() { return imejUrl; }
    public void setImejUrl(String imejUrl) { this.imejUrl = imejUrl; }
    public Integer getTurutan() { return turutan; }
    public void setTurutan(Integer turutan) { this.turutan = turutan; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
