package com.example.myapp.web;

import jakarta.validation.constraints.*;

import java.util.List;

public class PenggunaForm {
    private Long id;

    @NotBlank(message = "No. pengenalan wajib")
    @Size(max = 30, message = "Maksimum 30 aksara")
    private String noPengenalan;

    @NotBlank(message = "Emel wajib")
    @Email(message = "Format emel tidak sah")
    private String emel;

    @NotBlank(message = "Nama wajib")
    @Size(max = 150)
    private String nama;

    @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "No. telefon tidak sah")
    private String noTelefon;

    private String kataLaluan;
    private boolean aktif = true;

    /** Peranan dipilih (checkbox). null = jangan ubah peranan (digunakan oleh API). */
    @NotEmpty(message = "Pilih sekurang-kurangnya satu peranan")
    private List<Long> idPeranan;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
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
    public void setAktif(boolean v) { this.aktif = v; }
    public List<Long> getIdPeranan() { return idPeranan; }
    public void setIdPeranan(List<Long> v) { this.idPeranan = v; }
}
