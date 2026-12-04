package com.example.myapp.web;

import jakarta.validation.constraints.*;

public class PenggunaPerananForm {
    private Long id;

    @NotNull(message = "Pengguna wajib dipilih")
    private Long idPengguna;

    @NotNull(message = "Peranan wajib dipilih")
    private Long idPeranan;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public Long getIdPengguna() { return idPengguna; }
    public void setIdPengguna(Long v) { this.idPengguna = v; }
    public Long getIdPeranan() { return idPeranan; }
    public void setIdPeranan(Long v) { this.idPeranan = v; }
}
