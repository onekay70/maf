package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "peranan")
public class Peranan extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String kod;

    @Column(nullable = false, length = 200)
    private String keterangan;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
}
