package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class KodForm {
    private Long id;

    @NotBlank(message = "Kod wajib")
    @Size(max = 50, message = "Maksimum 50 aksara")
    private String kod;

    @NotBlank(message = "Keterangan wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String keterangan;

    @NotNull(message = "Turutan wajib")
    @Min(value = 0, message = "Tidak boleh negatif")
    private Integer turutan = 0;

    private boolean flagAktif = true;

    /** Id kod induk (hanya untuk jenis berhierarki: Daerah, Mukim, Bandar). */
    private Long idInduk;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getKod() { return kod; }
    public void setKod(String v) { this.kod = v; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String v) { this.keterangan = v; }
    public Integer getTurutan() { return turutan; }
    public void setTurutan(Integer v) { this.turutan = v; }
    public boolean isFlagAktif() { return flagAktif; }
    public void setFlagAktif(boolean v) { this.flagAktif = v; }
    public Long getIdInduk() { return idInduk; }
    public void setIdInduk(Long v) { this.idInduk = v; }
}
