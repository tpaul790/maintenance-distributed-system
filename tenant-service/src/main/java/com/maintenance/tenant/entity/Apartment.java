package com.maintenance.tenant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "apartments")
public class Apartment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scara_id", nullable = false)
    private Scara scara;

    @Column(name = "numar_apartament", nullable = false, length = 20)
    private String numarApartament;

    @Column(name = "suprafata_utila", nullable = false)
    private Double suprafataUtila;

    @Column(name = "numar_persoane", nullable = false)
    private Integer numarPersoane;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private TenantUser user;

    protected Apartment() {
    }

    public Apartment(Scara scara, String numarApartament, Double suprafataUtila, Integer numarPersoane, TenantUser user) {
        this.scara = scara;
        this.numarApartament = numarApartament;
        this.suprafataUtila = suprafataUtila;
        this.numarPersoane = numarPersoane;
        this.user = user;
    }

    public UUID getId() {
        return id;
    }

    public Scara getScara() {
        return scara;
    }

    public void setScara(Scara scara) {
        this.scara = scara;
    }

    public String getNumarApartament() {
        return numarApartament;
    }

    public void setNumarApartament(String numarApartament) {
        this.numarApartament = numarApartament;
    }

    public Double getSuprafataUtila() {
        return suprafataUtila;
    }

    public void setSuprafataUtila(Double suprafataUtila) {
        this.suprafataUtila = suprafataUtila;
    }

    public Integer getNumarPersoane() {
        return numarPersoane;
    }

    public void setNumarPersoane(Integer numarPersoane) {
        this.numarPersoane = numarPersoane;
    }

    public TenantUser getUser() {
        return user;
    }

    public void setUser(TenantUser user) {
        this.user = user;
    }
}
