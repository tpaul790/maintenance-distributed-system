package com.maintenance.tenant.exception;

public class EntranceNotEmptyException extends RuntimeException {
    public EntranceNotEmptyException() {
        super("Entrance still has apartments; delete them first");
    }
}
