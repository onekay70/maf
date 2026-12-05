package com.samara.myapp.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "token_reset")
public class ResetToken {
    public static final String RESET = "RESET";
    public static final String AKTIVASI = "AKTIVASI";
    public static final String EMEL = "EMEL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_pengguna", nullable = false)
    private Pengguna pengguna;

    @Column(nullable = false, unique = true, length = 100)
    private String token;

    @Column(name = "tamat_tempoh", nullable = false)
    private LocalDateTime tamatTempoh;

    @Column(nullable = false)
    private boolean digunakan;

    @Column(nullable = false, length = 20)
    private String jenis = RESET;

    /** Emel baharu yang menunggu pengesahan (hanya untuk jenis EMEL). */
    @Column(name = "emel_baharu", length = 150)
    private String emelBaharu;

    public Long getId() { return id; }
    public Pengguna getPengguna() { return pengguna; }
    public void setPengguna(Pengguna pengguna) { this.pengguna = pengguna; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public LocalDateTime getTamatTempoh() { return tamatTempoh; }
    public void setTamatTempoh(LocalDateTime tamatTempoh) { this.tamatTempoh = tamatTempoh; }
    public boolean isDigunakan() { return digunakan; }
    public void setDigunakan(boolean digunakan) { this.digunakan = digunakan; }
    public String getJenis() { return jenis; }
    public void setJenis(String jenis) { this.jenis = jenis; }
    public String getEmelBaharu() { return emelBaharu; }
    public void setEmelBaharu(String emelBaharu) { this.emelBaharu = emelBaharu; }
}
