package com.maintenance.auth.exception;

public class UnauthenticatedException extends RuntimeException {
    public UnauthenticatedException() {
        super("Missing or invalid JWT");
    }
}
