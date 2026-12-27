package net.devguard.auth.ws.rest.dto;

import java.util.List;

/**
 * Response of POST /api/users/lookup (camelCase, stable contract).
 *
 * @param users    existing accounts, in the requested order; {@code id} is a
 *                 JSON number with the same value as the JWT {@code sub} claim
 * @param notFound submitted values (trimmed, deduplicated) matching no account
 */
public record UserLookupResponse(List<UserSummary> users, List<String> notFound) {

    /** Minimal account view: no password, provider, dates or role. */
    public record UserSummary(Long id, String email, String username, boolean enabled) {
    }
}
