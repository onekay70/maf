package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "pengguna")
public class Pengguna extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "no_pengenalan", nullable = false, unique = true, length = 30)
    private String noPengenalan;

    @Column(length = 100)
    private String emel;

    @Column(nullable = false, length = 150)
    private String nama;

    @Column(name = "no_telefon", length = 20)
    private String noTelefon;

    @Column(name = "kata_laluan", nullable = false)
    private String kataLaluan;

    private boolean aktif = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNoPengenalan() { return noPengenalan; }
    public void setNoPengenalan(String v) { this.noPengenalan = v; }
    public String getEmel() { return emel; }
    public void setEmel(String v) { this.emel = v; }
    public String getNama() { return nama; }
    public void setNama(String v) { this.nama = v; }
    public String getNoTelefon() { return noTelefon; }
    public void setNoTelefon(String v) { this.noTelefon = v; }
    public String getKataLaluan() { return kataLaluan; }
    public void setKataLaluan(String v) { this.kataLaluan = v; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
