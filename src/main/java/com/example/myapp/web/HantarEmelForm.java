package com.example.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public class HantarEmelForm {
    @NotBlank(message = "Subjek wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String subjek;

    @NotBlank(message = "Kandungan wajib")
    @Size(max = 20000, message = "Maksimum 20000 aksara")
    private String kandungan;

    @Pattern(regexp = "^(TEKS|HTML)$", message = "Format mesti TEKS atau HTML")
    private String format = "TEKS";

    private String kodTemplat;
    private List<Long> idPengguna;
    private Long idPeranan;

    @Size(max = 10000, message = "Terlalu panjang")
    private String alamatLain;

    public String getSubjek() { return subjek; }
    public void setSubjek(String v) { this.subjek = v; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String v) { this.kandungan = v; }
    public String getFormat() { return format; }
    public void setFormat(String v) { this.format = v; }
    public String getKodTemplat() { return kodTemplat; }
    public void setKodTemplat(String v) { this.kodTemplat = v; }
    public List<Long> getIdPengguna() { return idPengguna; }
    public void setIdPengguna(List<Long> v) { this.idPengguna = v; }
    public Long getIdPeranan() { return idPeranan; }
    public void setIdPeranan(Long v) { this.idPeranan = v; }
    public String getAlamatLain() { return alamatLain; }
    public void setAlamatLain(String v) { this.alamatLain = v; }
}
