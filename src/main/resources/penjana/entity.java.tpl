package com.samara.myapp.modul.@@PKG@@;

import com.samara.myapp.domain.Auditable;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** @@LABEL@@ (dijana oleh Penjana CRUD). Sunting bebas. */
@Entity
@Table(name = "@@TABLE@@")
public class @@ENTITY@@ extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

@@ENTITY_FIELDS@@
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

@@ENTITY_ACCESSORS@@}
