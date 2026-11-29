package com.maintenance.tenant.exception;

public class DuplicateEntranceException extends RuntimeException {
    public DuplicateEntranceException(String name) {
        super("Entrance " + name + " already exists in this building");
    }
}
