package net.devguard.auth.ws.rest.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of POST /api/users/lookup.
 *
 * Any string is accepted: an entry that cannot match an account simply
 * comes back in {@code notFound} (malformed values are not a 400).
 */
public record UserLookupRequest(
        @NotNull(message = "emails is required")
        @NotEmpty(message = "emails must not be empty")
        @Size(max = 50, message = "at most 50 emails per call")
        List<String> emails) {
}
