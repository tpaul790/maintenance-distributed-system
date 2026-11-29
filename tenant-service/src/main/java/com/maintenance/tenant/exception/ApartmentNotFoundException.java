package com.maintenance.tenant.exception;

public class ApartmentNotFoundException extends RuntimeException {
    public ApartmentNotFoundException() {
        super("Apartment not found in the current user's building");
    }
}
