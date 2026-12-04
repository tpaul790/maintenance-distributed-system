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
@Table(name = "apartments")
public class ApartmentRef {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entrance_id", nullable = false)
    private EntranceRef entrance;

    @Column(name = "apartment_number", nullable = false, length = 20)
    private String apartmentNumber;

    @Column(name = "usable_area", nullable = false)
    private Double usableArea;

    @Column(name = "persons_count", nullable = false)
    private Integer personsCount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserRef user;

    protected ApartmentRef() {
    }

    public ApartmentRef(UUID id, EntranceRef entrance, String apartmentNumber, Double usableArea, Integer personsCount, UserRef user) {
        this.id = id;
        this.entrance = entrance;
        this.apartmentNumber = apartmentNumber;
        this.usableArea = usableArea;
        this.personsCount = personsCount;
        this.user = user;
    }

    public UUID getId() {
        return id;
    }

    public EntranceRef getEntrance() {
        return entrance;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public Double getUsableArea() {
        return usableArea;
    }

    public Integer getPersonsCount() {
        return personsCount;
    }

    public UserRef getUser() {
        return user;
    }
}
