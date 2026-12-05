package com.example.myapp.domain.kod;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "kod_mukim")
public class Mukim extends KodBase {

    @ManyToOne
    @JoinColumn(name = "id_induk")
    private Daerah induk;

    @Override
    public KodBase getInduk() { return induk; }

    @Override
    public void setInduk(KodBase induk) {
        if (induk != null && !(induk instanceof Daerah)) {
            throw new IllegalArgumentException("Induk Mukim mesti Daerah");
        }
        this.induk = (Daerah) induk;
    }
}
