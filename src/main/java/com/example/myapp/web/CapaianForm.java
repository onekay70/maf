package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class CapaianForm {
    private Long id;

    @NotNull(message = "Modul wajib dipilih")
    private Long idModul;

    @NotNull(message = "Peranan wajib dipilih")
    private Long idPeranan;

    private Integer susunan;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public Long getIdModul() { return idModul; }
    public void setIdModul(Long v) { this.idModul = v; }
    public Long getIdPeranan() { return idPeranan; }
    public void setIdPeranan(Long v) { this.idPeranan = v; }
    public Integer getSusunan() { return susunan; }
    public void setSusunan(Integer v) { this.susunan = v; }
}
