package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "templat_emel")
public class TemplatEmel extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String kod;

    @Column(nullable = false, length = 150)
    private String nama;

    @Column(nullable = false, length = 200)
    private String subjek;

    @Column(nullable = false, columnDefinition = "text")
    private String kandungan;

    @Column(nullable = false)
    private boolean html = true;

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
    public boolean isHtml() { return html; }
    public void setHtml(boolean html) { this.html = html; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
