package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class KatalogForm {
    private Long id;

    @NotBlank(message = "Tajuk wajib")
    @Size(max = 150, message = "Maksimum 150 aksara")
    private String tajuk;

    @Size(max = 500, message = "Maksimum 500 aksara")
    private String keterangan;

    @Size(max = 50, message = "Maksimum 50 aksara")
    private String kategori;

    @Size(max = 300)
    @Pattern(regexp = "^$|^(https?://|/uploads/).+", message = "URL mesti bermula dengan http://, https:// atau /uploads/")
    private String imejUrl;

    @NotNull(message = "Turutan wajib")
    @Min(value = 0, message = "Tidak boleh negatif")
    private Integer turutan = 0;

    private boolean aktif = true;
    private boolean buangImej;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getTajuk() { return tajuk; }
    public void setTajuk(String v) { this.tajuk = v; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String v) { this.keterangan = v; }
    public String getKategori() { return kategori; }
    public void setKategori(String v) { this.kategori = v; }
    public String getImejUrl() { return imejUrl; }
    public void setImejUrl(String v) { this.imejUrl = v; }
    public Integer getTurutan() { return turutan; }
    public void setTurutan(Integer v) { this.turutan = v; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean v) { this.aktif = v; }
    public boolean isBuangImej() { return buangImej; }
    public void setBuangImej(boolean v) { this.buangImej = v; }
}
