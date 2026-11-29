package com.maintenance.tenant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "buildings")
public class Building {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String address;

    @Column(name = "admin_id", nullable = false)
    private UUID adminId;

    protected Building() {
    }

    public UUID getId() { return id; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public UUID getAdminId() { return adminId; }
}
