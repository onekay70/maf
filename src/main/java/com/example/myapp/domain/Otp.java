package com.example.myapp.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otp")
public class Otp {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_pengguna", nullable = false)
    private Pengguna pengguna;

    @Column(nullable = false, unique = true, length = 64)
    private String rujukan;

    @Column(name = "kod_hash", nullable = false, length = 100)
    private String kodHash;

    @Column(name = "tamat_tempoh", nullable = false)
    private LocalDateTime tamatTempoh;

    @Column(nullable = false)
    private LocalDateTime dicipta;

    @Column(nullable = false)
    private int cubaan;

    @Column(nullable = false)
    private boolean digunakan;

    public Long getId() { return id; }
    public Pengguna getPengguna() { return pengguna; }
    public void setPengguna(Pengguna pengguna) { this.pengguna = pengguna; }
    public String getRujukan() { return rujukan; }
    public void setRujukan(String rujukan) { this.rujukan = rujukan; }
    public String getKodHash() { return kodHash; }
    public void setKodHash(String kodHash) { this.kodHash = kodHash; }
    public LocalDateTime getTamatTempoh() { return tamatTempoh; }
    public void setTamatTempoh(LocalDateTime tamatTempoh) { this.tamatTempoh = tamatTempoh; }
    public LocalDateTime getDicipta() { return dicipta; }
    public void setDicipta(LocalDateTime dicipta) { this.dicipta = dicipta; }
    public int getCubaan() { return cubaan; }
    public void setCubaan(int cubaan) { this.cubaan = cubaan; }
    public boolean isDigunakan() { return digunakan; }
    public void setDigunakan(boolean digunakan) { this.digunakan = digunakan; }
}
