package com.maintenance.utility.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "scari")
public class ScaraRef {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String denumire;

    protected ScaraRef() {
    }

    public ScaraRef(UUID id, String denumire) {
        this.id = id;
        this.denumire = denumire;
    }

    public UUID getId() {
        return id;
    }

    public String getDenumire() {
        return denumire;
    }
}
