package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "emel_templat")
public class EmelTemplat extends Auditable {
    public static final String TEKS = "TEKS";
    public static final String HTML = "HTML";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String kod;

    @Column(nullable = false, length = 100)
    private String nama;

    @Column(nullable = false, length = 200)
    private String subjek;

    @Column(nullable = false, columnDefinition = "text")
    private String kandungan;

    @Column(nullable = false, length = 10)
    private String format = TEKS;

    @Column(nullable = false)
    private boolean aktif = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getSubjek() { return subjek; }
    public void setSubjek(String subjek) { this.subjek = subjek; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String kandungan) { this.kandungan = kandungan; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
