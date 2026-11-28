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
    @JoinColumn(name = "scara_id", nullable = false)
    private ScaraRef scara;

    @Column(name = "numar_apartament", nullable = false, length = 20)
    private String numarApartament;

    @Column(name = "suprafata_utila", nullable = false)
    private Double suprafataUtila;

    @Column(name = "numar_persoane", nullable = false)
    private Integer numarPersoane;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserRef user;

    protected ApartmentRef() {
    }

    public ApartmentRef(UUID id, ScaraRef scara, String numarApartament, Double suprafataUtila, Integer numarPersoane, UserRef user) {
        this.id = id;
        this.scara = scara;
        this.numarApartament = numarApartament;
        this.suprafataUtila = suprafataUtila;
        this.numarPersoane = numarPersoane;
        this.user = user;
    }

    public UUID getId() {
        return id;
    }

    public ScaraRef getScara() {
        return scara;
    }

    public String getNumarApartament() {
        return numarApartament;
    }

    public Double getSuprafataUtila() {
        return suprafataUtila;
    }

    public Integer getNumarPersoane() {
        return numarPersoane;
    }

    public UserRef getUser() {
        return user;
    }
}
