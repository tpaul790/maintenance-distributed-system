package com.maintenance.tenant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "apartments")
public class Apartment {

    @Id
    private UUID id;

    @Column(name = "entrance_id", nullable = false)
    private UUID entranceId;

    @Column(name = "apartment_number", nullable = false, length = 20)
    private String number;

    @Column(name = "usable_area", nullable = false)
    private Double usableArea;

    @Column(name = "persons_count", nullable = false)
    private Integer occupants;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserRef user;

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

    public UserRef getUser() {
        return user;
    }

    public void setUser(UserRef user) {
        this.user = user;
    }
}
