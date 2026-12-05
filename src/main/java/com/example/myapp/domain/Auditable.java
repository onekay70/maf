package com.example.myapp.domain;

import com.example.myapp.audit.AuditTrailListener;
import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Map;

@MappedSuperclass
@EntityListeners({AuditingEntityListener.class, AuditTrailListener.class})
public abstract class Auditable {

    @CreatedBy
    @Column(name = "id_daftar", updatable = false, length = 50)
    private String idDaftar;

    @CreatedDate
    @Column(name = "tarikh_daftar", updatable = false)
    private LocalDateTime tarikhDaftar;

    @LastModifiedBy
    @Column(name = "id_kemaskini", length = 50)
    private String idKemaskini;

    @LastModifiedDate
    @Column(name = "tarikh_kemaskini")
    private LocalDateTime tarikhKemaskini;

    /** Gambar nilai medan terakhir diketahui; digunakan oleh jejak audit untuk menunjukkan beza lama/baru. */
    @Transient
    private transient Map<String, String> auditSnapshot;

    public String getIdDaftar() { return idDaftar; }
    public LocalDateTime getTarikhDaftar() { return tarikhDaftar; }
    public String getIdKemaskini() { return idKemaskini; }
    public LocalDateTime getTarikhKemaskini() { return tarikhKemaskini; }

    public Map<String, String> auditSnapshot() { return auditSnapshot; }
    public void auditSnapshot(Map<String, String> s) { this.auditSnapshot = s; }
}
