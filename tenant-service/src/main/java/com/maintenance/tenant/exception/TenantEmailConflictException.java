package com.maintenance.tenant.exception;

public class TenantEmailConflictException extends RuntimeException {
    public TenantEmailConflictException() {
        super("This email cannot be assigned as a tenant");
    }
}
