package com.saferide.backend.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Single source of truth for browser origins allowed to call the API
 * (REST CORS and the /ws handshake).
 *
 * Built-in origins cover local development and mobile web views.
 * Production web origins (Vercel sites, custom domains) come from the
 * SAFERIDE_CORS_ALLOWED_ORIGINS environment variable as a comma-separated
 * list, so adding a site needs a restart, not a rebuild.
 */
final class CorsOrigins {

    private static final List<String> BUILT_IN = List.of(
            "http://localhost:*",
            "https://*.saferide.app",
            "capacitor://localhost",
            "ionic://localhost"
    );

    private CorsOrigins() {
    }

    static List<String> resolve(String extraCommaSeparated) {
        List<String> origins = new ArrayList<>(BUILT_IN);
        if (extraCommaSeparated != null && !extraCommaSeparated.isBlank()) {
            Arrays.stream(extraCommaSeparated.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(origins::add);
        }
        return origins;
    }
}