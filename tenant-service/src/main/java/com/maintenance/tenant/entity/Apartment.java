package com.maintenance.tenant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "apartments")
public class Apartment {

    @Id
    private UUID id;

    @Column(name = "scara_id", nullable = false)
    private UUID entranceId;

    @Column(name = "numar_apartament", nullable = false, length = 20)
    private String number;

    @Column(name = "suprafata_utila", nullable = false)
    private Double usableArea;

    @Column(name = "numar_persoane", nullable = false)
    private Integer occupants;

    @Column(name = "user_id")
    private UUID userId;

    protected Apartment() {}

    public Apartment(UUID entranceId, String number, Double usableArea, Integer occupants) {
        this.id = UUID.randomUUID();
        this.entranceId = entranceId;
        this.number = number;
        this.usableArea = usableArea;
        this.occupants = occupants;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEntranceId() {
        return entranceId;
    }

    public void setEntranceId(UUID entranceId) {
        this.entranceId = entranceId;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public Double getUsableArea() {
        return usableArea;
    }

    public void setUsableArea(Double usableArea) {
        this.usableArea = usableArea;
    }

    public Integer getOccupants() {
        return occupants;
    }

    public void setOccupants(Integer occupants) {
        this.occupants = occupants;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }
}
