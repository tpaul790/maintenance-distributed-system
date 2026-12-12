package com.maintenance.tenant.exception;

public class AuthServiceUnavailableException extends RuntimeException {
    public AuthServiceUnavailableException() {
        super("Could not reach the account service");
    }
}
