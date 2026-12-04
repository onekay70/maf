package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class ModulForm {
    private Long id;

    @NotBlank(message = "Kod wajib")
    @Size(max = 50)
    private String kod;

    @NotBlank(message = "Keterangan wajib")
    @Size(max = 200)
    private String keterangan;

    private Integer susunan;

    private Long idModul;

    @Size(max = 200)
    private String url;

    @Size(max = 50)
    private String ikon;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getKod() { return kod; }
    public void setKod(String v) { this.kod = v; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String v) { this.keterangan = v; }
    public Integer getSusunan() { return susunan; }
    public void setSusunan(Integer v) { this.susunan = v; }
    public Long getIdModul() { return idModul; }
    public void setIdModul(Long v) { this.idModul = v; }
    public String getUrl() { return url; }
    public void setUrl(String v) { this.url = v; }
    public String getIkon() { return ikon; }
    public void setIkon(String v) { this.ikon = v; }
}
