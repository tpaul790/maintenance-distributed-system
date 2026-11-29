package com.maintenance.gateway.route;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.function.ServerRequest;

import java.util.function.Function;

/**
 * Forwards the authenticated caller's identity to downstream services as trusted headers.
 * Any client-supplied values are stripped first so they cannot be spoofed through the gateway.
 */
public final class IdentityHeaders {

    public static final String USER_ID = "X-User-Id";

    private IdentityHeaders() {
    }

    public static Function<ServerRequest, ServerRequest> forward() {
        return request -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            Object userId = auth != null ? auth.getDetails() : null;
            return ServerRequest.from(request)
                    .headers(h -> {
                        h.remove(USER_ID);
                        if (userId instanceof String id) {
                            h.set(USER_ID, id);
                        }
                    })
                    .build();
        };
    }
}
