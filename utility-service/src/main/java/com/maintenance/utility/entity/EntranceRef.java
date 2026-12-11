package com.maintenance.utility.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "entrances")
public class EntranceRef {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    private BuildingRef building;

    protected EntranceRef() {
    }

    public EntranceRef(UUID id, String name, BuildingRef building) {
        this.id = id;
        this.name = name;
        this.building = building;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BuildingRef getBuilding() {
        return building;
    }
}
