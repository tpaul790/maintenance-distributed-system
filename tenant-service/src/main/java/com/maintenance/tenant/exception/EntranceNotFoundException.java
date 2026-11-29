package com.maintenance.tenant.exception;

public class EntranceNotFoundException extends RuntimeException {
    public EntranceNotFoundException() {
        super("Entrance not found in the current user's building");
    }
}
