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

    @Column(name = "total_amount", nullable = false)
    private Double totalAmount;

    @Column(name = "billing_month", nullable = false)
    private LocalDate billingMonth;

    @Column(name = "published", nullable = false)
    private Boolean published;

    protected Bill() {
    }

    public Bill(ApartmentRef apartment, Double totalAmount, LocalDate billingMonth, Boolean published) {
        this.apartment = apartment;
        this.totalAmount = totalAmount;
        this.billingMonth = billingMonth;
        this.published = published;
    }

    public UUID getId() {
        return id;
    }

    public ApartmentRef getApartment() {
        return apartment;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public LocalDate getBillingMonth() {
        return billingMonth;
    }

    /** A published bill is visible to the tenant and can no longer be changed. */
    public boolean isPublished() {
        return Boolean.TRUE.equals(published);
    }

    public void publish() {
        this.published = true;
    }
}
