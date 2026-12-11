package com.maintenance.auth.exception;

public class NotATenantException extends RuntimeException {
    public NotATenantException() {
        super("This email belongs to an account that cannot be assigned as a tenant");
    }
}
