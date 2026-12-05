package com.example.myapp.domain.kod;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "kod_daerah")
public class Daerah extends KodBase {

    @ManyToOne
    @JoinColumn(name = "id_induk")
    private Negeri induk;

    @Override
    public KodBase getInduk() { return induk; }

    @Override
    public void setInduk(KodBase induk) {
        if (induk != null && !(induk instanceof Negeri)) {
            throw new IllegalArgumentException("Induk Daerah mesti Negeri");
        }
        this.induk = (Negeri) induk;
    }
}
