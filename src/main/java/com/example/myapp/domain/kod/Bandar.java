package com.example.myapp.domain.kod;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "kod_bandar")
public class Bandar extends KodBase {

    @ManyToOne
    @JoinColumn(name = "id_induk")
    private Poskod induk;

    @Override
    public KodBase getInduk() { return induk; }

    @Override
    public void setInduk(KodBase induk) {
        if (induk != null && !(induk instanceof Poskod)) {
            throw new IllegalArgumentException("Induk Bandar mesti Poskod");
        }
        this.induk = (Poskod) induk;
    }
}
