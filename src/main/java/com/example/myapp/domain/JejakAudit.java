package com.example.myapp.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/** Baca sahaja. Rekod ditulis oleh AuditTrailService (JDBC). */
@Entity
@Immutable
@Table(name = "jejak_audit")
public class JejakAudit {
    @Id
    private Long id;
    private LocalDateTime tarikh;
    private String pengguna;
    private String tindakan;
    private String entiti;
    @Column(name = "id_entiti")
    private String idEntiti;
    @Column(columnDefinition = "text")
    private String butiran;
    @Column(name = "alamat_ip")
    private String alamatIp;

    public Long getId() { return id; }
    public LocalDateTime getTarikh() { return tarikh; }
    public String getPengguna() { return pengguna; }
    public String getTindakan() { return tindakan; }
    public String getEntiti() { return entiti; }
    public String getIdEntiti() { return idEntiti; }
    public String getButiran() { return butiran; }
    public String getAlamatIp() { return alamatIp; }
}
