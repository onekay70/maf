package com.example.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EmelTemplatForm {
    private Long id;

    @NotBlank(message = "Kod wajib")
    @Pattern(regexp = "^[A-Za-z0-9_]{2,50}$", message = "2-50 aksara: huruf, nombor atau _")
    private String kod;

    @NotBlank(message = "Nama wajib")
    @Size(max = 100, message = "Maksimum 100 aksara")
    private String nama;

    @NotBlank(message = "Subjek wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String subjek;

    @NotBlank(message = "Kandungan wajib")
    @Size(max = 20000, message = "Maksimum 20000 aksara")
    private String kandungan;

    @Pattern(regexp = "^(TEKS|HTML)$", message = "Format mesti TEKS atau HTML")
    private String format = "TEKS";

    private boolean aktif = true;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getKod() { return kod; }
    public void setKod(String v) { this.kod = v; }
    public String getNama() { return nama; }
    public void setNama(String v) { this.nama = v; }
    public String getSubjek() { return subjek; }
    public void setSubjek(String v) { this.subjek = v; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String v) { this.kandungan = v; }
    public String getFormat() { return format; }
    public void setFormat(String v) { this.format = v; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean v) { this.aktif = v; }
}
