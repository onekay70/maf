package com.example.myapp.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "post")
public class Post extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String tajuk;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(length = 500)
    private String ringkasan;

    @Column(nullable = false, columnDefinition = "text")
    private String kandungan;

    @Column(name = "imej_url", length = 300)
    private String imejUrl;

    @Column(length = 100)
    private String penulis;

    @Column(name = "tarikh_terbit")
    private LocalDate tarikhTerbit;

    @Column(nullable = false)
    private boolean terbit = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTajuk() { return tajuk; }
    public void setTajuk(String tajuk) { this.tajuk = tajuk; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getRingkasan() { return ringkasan; }
    public void setRingkasan(String ringkasan) { this.ringkasan = ringkasan; }
    public String getKandungan() { return kandungan; }
    public void setKandungan(String kandungan) { this.kandungan = kandungan; }
    public String getImejUrl() { return imejUrl; }
    public void setImejUrl(String imejUrl) { this.imejUrl = imejUrl; }
    public String getPenulis() { return penulis; }
    public void setPenulis(String penulis) { this.penulis = penulis; }
    public LocalDate getTarikhTerbit() { return tarikhTerbit; }
    public void setTarikhTerbit(LocalDate tarikhTerbit) { this.tarikhTerbit = tarikhTerbit; }
    public boolean isTerbit() { return terbit; }
    public void setTerbit(boolean terbit) { this.terbit = terbit; }
}
