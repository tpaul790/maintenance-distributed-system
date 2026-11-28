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
@Table(name = "index_logs")
public class IndexLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private ApartmentRef apartment;

    @Column(name = "index_apa_rece", nullable = false)
    private Double indexApaRece;

    @Column(name = "index_apa_calda", nullable = false)
    private Double indexApaCalda;

    @Column(name = "data_transmisiei", nullable = false)
    private LocalDate dataTransmisiei;

    protected IndexLog() {
    }

    public IndexLog(ApartmentRef apartment, Double indexApaRece, Double indexApaCalda, LocalDate dataTransmisiei) {
        this.apartment = apartment;
        this.indexApaRece = indexApaRece;
        this.indexApaCalda = indexApaCalda;
        this.dataTransmisiei = dataTransmisiei;
    }

    public UUID getId() {
        return id;
    }

    public ApartmentRef getApartment() {
        return apartment;
    }

    public void setApartment(ApartmentRef apartment) {
        this.apartment = apartment;
    }

    public Double getIndexApaRece() {
        return indexApaRece;
    }

    public void setIndexApaRece(Double indexApaRece) {
        this.indexApaRece = indexApaRece;
    }

    public Double getIndexApaCalda() {
        return indexApaCalda;
    }

    public void setIndexApaCalda(Double indexApaCalda) {
        this.indexApaCalda = indexApaCalda;
    }

    public LocalDate getDataTransmisiei() {
        return dataTransmisiei;
    }

    public void setDataTransmisiei(LocalDate dataTransmisiei) {
        this.dataTransmisiei = dataTransmisiei;
    }
}
