package com.maintenance.tenant.exception;

public class ApartmentOccupiedException extends RuntimeException {
    public ApartmentOccupiedException() {
        super("Apartment already has a tenant");
    }
}
