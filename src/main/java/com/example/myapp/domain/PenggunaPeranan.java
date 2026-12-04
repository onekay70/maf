package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "pengguna_peranan",
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_pengguna", "id_peranan"}))
public class PenggunaPeranan extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_pengguna", nullable = false)
    private Pengguna pengguna;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_peranan", nullable = false)
    private Peranan peranan;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pengguna getPengguna() { return pengguna; }
    public void setPengguna(Pengguna pengguna) { this.pengguna = pengguna; }
    public Peranan getPeranan() { return peranan; }
    public void setPeranan(Peranan peranan) { this.peranan = peranan; }
}
