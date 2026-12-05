package com.example.myapp.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TemplatEmelForm {
    private Long id;

    @NotBlank(message = "Kod wajib")
    @Size(max = 50, message = "Maksimum 50 aksara")
    @Pattern(regexp = "^[A-Z0-9_]+$", message = "Huruf besar, nombor dan _ sahaja")
    private String kod;

    @NotBlank(message = "Nama wajib")
    @Size(max = 150, message = "Maksimum 150 aksara")
    private String nama;

    @NotBlank(message = "Subjek wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String subjek;

    @NotBlank(message = "Kandungan wajib")
    private String kandungan;

    private boolean html = true;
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
    public boolean isHtml() { return html; }
    public void setHtml(boolean v) { this.html = v; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean v) { this.aktif = v; }
}
