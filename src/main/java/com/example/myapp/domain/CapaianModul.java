package com.example.myapp.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "capaian_modul",
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_modul", "id_peranan"}))
public class CapaianModul extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_modul", nullable = false)
    private Modul modul;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_peranan", nullable = false)
    private Peranan peranan;

    private Integer susunan;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Modul getModul() { return modul; }
    public void setModul(Modul modul) { this.modul = modul; }
    public Peranan getPeranan() { return peranan; }
    public void setPeranan(Peranan peranan) { this.peranan = peranan; }
    public Integer getSusunan() { return susunan; }
    public void setSusunan(Integer susunan) { this.susunan = susunan; }
}
