package com.maintenance.tenant.exception;

public class DuplicateApartmentException extends RuntimeException {
    public DuplicateApartmentException(String number) {
        super("Apartment " + number + " already exists in this entrance");
    }
}
