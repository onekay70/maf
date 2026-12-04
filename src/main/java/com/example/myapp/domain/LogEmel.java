package com.example.myapp.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "log_emel")
public class LogEmel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime tarikh = LocalDateTime.now();

    @Column(nullable = false, length = 150)
    private String kepada;

    @Column(nullable = false, length = 200)
    private String subjek;

    @Column(length = 30)
    private String jenis;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(columnDefinition = "text")
    private String ralat;

    @Column(length = 50)
    private String pengguna;

    public Long getId() { return id; }
    public LocalDateTime getTarikh() { return tarikh; }
    public void setTarikh(LocalDateTime tarikh) { this.tarikh = tarikh; }
    public String getKepada() { return kepada; }
    public void setKepada(String kepada) { this.kepada = kepada; }
    public String getSubjek() { return subjek; }
    public void setSubjek(String subjek) { this.subjek = subjek; }
    public String getJenis() { return jenis; }
    public void setJenis(String jenis) { this.jenis = jenis; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRalat() { return ralat; }
    public void setRalat(String ralat) { this.ralat = ralat; }
    public String getPengguna() { return pengguna; }
    public void setPengguna(String pengguna) { this.pengguna = pengguna; }
}
