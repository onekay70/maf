package com.example.myapp.domain.kod;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/** Kod yang mempunyai induk (cth Daerah -> Negeri). id_induk merujuk jadual kod induk. */
@MappedSuperclass
public abstract class KodBerinduk extends KodBase {
    @Column(name = "id_induk")
    private Long idInduk;

    public Long getIdInduk() { return idInduk; }
    public void setIdInduk(Long idInduk) { this.idInduk = idInduk; }
}
