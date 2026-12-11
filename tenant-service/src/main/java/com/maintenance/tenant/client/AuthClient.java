package com.maintenance.tenant.client;

import com.maintenance.tenant.exception.AuthServiceUnavailableException;
import com.maintenance.tenant.exception.TenantEmailConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.UUID;

@Component
public class AuthClient {

    private final RestClient restClient;

    public AuthClient(@Value("${auth-service.url}") String authServiceUrl) {
        this.restClient = RestClient.create(authServiceUrl);
    }

    public UUID findOrCreateTenant(String email) {
        try {
            TenantAccount account = restClient.post()
                    .uri("/internal/users/tenants")
                    .body(Map.of("email", email))
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.CONFLICT.value(), (req, res) -> {
                        throw new TenantEmailConflictException();
                    })
                    .body(TenantAccount.class);
            if (account == null || account.id() == null) {
                throw new AuthServiceUnavailableException();
            }
            return account.id();
        } catch (RestClientException ex) {
            throw new AuthServiceUnavailableException();
        }
    }

    record TenantAccount(UUID id, String email) {
    }
}
