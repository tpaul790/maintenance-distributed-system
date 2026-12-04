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

    @Column(name = "cold_water_index", nullable = false)
    private Double coldWaterIndex;

    @Column(name = "hot_water_index", nullable = false)
    private Double hotWaterIndex;

    @Column(name = "submitted_on", nullable = false)
    private LocalDate submittedOn;

    protected IndexLog() {
    }

    public IndexLog(ApartmentRef apartment, Double coldWaterIndex, Double hotWaterIndex, LocalDate submittedOn) {
        this.apartment = apartment;
        this.coldWaterIndex = coldWaterIndex;
        this.hotWaterIndex = hotWaterIndex;
        this.submittedOn = submittedOn;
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

    public Double getColdWaterIndex() {
        return coldWaterIndex;
    }

    public void setColdWaterIndex(Double coldWaterIndex) {
        this.coldWaterIndex = coldWaterIndex;
    }

    public Double getHotWaterIndex() {
        return hotWaterIndex;
    }

    public void setHotWaterIndex(Double hotWaterIndex) {
        this.hotWaterIndex = hotWaterIndex;
    }

    public LocalDate getSubmittedOn() {
        return submittedOn;
    }

    public void setSubmittedOn(LocalDate submittedOn) {
        this.submittedOn = submittedOn;
    }
}
