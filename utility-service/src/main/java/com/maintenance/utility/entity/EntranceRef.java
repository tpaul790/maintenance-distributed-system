package com.maintenance.utility.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "entrances")
public class EntranceRef {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    protected EntranceRef() {
    }

    public EntranceRef(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
