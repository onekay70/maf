package com.example.myapp.web;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class PostForm {
    private Long id;

    @NotBlank(message = "Tajuk wajib")
    @Size(max = 200, message = "Maksimum 200 aksara")
    private String tajuk;

    @Size(max = 200, message = "Maksimum 200 aksara")
    private String slug;

    @Size(max = 500, message = "Maksimum 500 aksara")
    private String ringkasan;

    @NotBlank(message = "Kandungan wajib")
    private String kandungan;

    @Size(max = 300)
    @Pattern(regexp = "^$|^(https?://|/uploads/).+", message = "URL mesti bermula dengan http://, https:// atau /uploads/")
    private String imejUrl;

    @Size(max = 100)
    private String penulis;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate tarikhTerbit;

    private boolean terbit = true;
    private boolean buangImej;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getTajuk() { return tajuk; }
    public void setTajuk(String v) { this.tajuk = v; }
    public String getSlug() { return slug; }
    public void setSlug(String v) { this.slug = v; }
    public String getRingkasan() { return ringkasan; }
    public void setRingkasan(String v) { this.ringkasan = v; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String v) { this.kandungan = v; }
    public String getImejUrl() { return imejUrl; }
    public void setImejUrl(String v) { this.imejUrl = v; }
    public String getPenulis() { return penulis; }
    public void setPenulis(String v) { this.penulis = v; }
    public LocalDate getTarikhTerbit() { return tarikhTerbit; }
    public void setTarikhTerbit(LocalDate v) { this.tarikhTerbit = v; }
    public boolean isTerbit() { return terbit; }
    public void setTerbit(boolean v) { this.terbit = v; }
    public boolean isBuangImej() { return buangImej; }
    public void setBuangImej(boolean v) { this.buangImej = v; }
}
