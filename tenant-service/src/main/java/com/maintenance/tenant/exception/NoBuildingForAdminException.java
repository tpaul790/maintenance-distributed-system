package com.maintenance.tenant.exception;

public class NoBuildingForAdminException extends RuntimeException {
    public NoBuildingForAdminException() {
        super("No building is administered by the current user");
    }
}
