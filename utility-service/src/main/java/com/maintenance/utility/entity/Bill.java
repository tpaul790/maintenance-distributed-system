package com.maintenance.utility.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bills")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private ApartmentRef apartment;

    @Column(name = "valoare_totala", nullable = false)
    private Double valoareTotala;

    @Column(name = "luna_facturare", nullable = false)
    private LocalDate lunaFacturare;

    @Column(name = "status_trimisa", nullable = false)
    private Boolean statusTrimisa;

    protected Bill() {
    }

    public Bill(ApartmentRef apartment, Double valoareTotala, LocalDate lunaFacturare, Boolean statusTrimisa) {
        this.apartment = apartment;
        this.valoareTotala = valoareTotala;
        this.lunaFacturare = lunaFacturare;
        this.statusTrimisa = statusTrimisa;
    }

    public UUID getId() {
        return id;
    }

    public ApartmentRef getApartment() {
        return apartment;
    }

    public Double getValoareTotala() {
        return valoareTotala;
    }

    public void setValoareTotala(Double valoareTotala) {
        this.valoareTotala = valoareTotala;
    }

    public LocalDate getLunaFacturare() {
        return lunaFacturare;
    }

    /** A published bill is visible to the tenant and can no longer be changed. */
    public boolean isPublished() {
        return Boolean.TRUE.equals(statusTrimisa);
    }

    public void publish() {
        this.statusTrimisa = true;
    }
}
