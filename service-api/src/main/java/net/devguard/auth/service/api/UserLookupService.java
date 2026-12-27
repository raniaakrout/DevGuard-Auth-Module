package net.devguard.auth.service.api;

import net.devguard.auth.infra.UserLookupResult;

import java.util.List;

/**
 * Batch lookup of accounts by email.
 *
 * Service-API layer - published contract consumed by ws-rest
 * (POST /api/users/lookup) and used by other modules to check that a
 * member exists before adding it to a team/project.
 */
public interface UserLookupService {

    /**
     * Resolve a list of submitted emails against the user table.
     *
     * <p>Matching is case-insensitive and ignores surrounding whitespace;
     * duplicate submissions are answered once (first occurrence wins).</p>
     *
     * @param emails submitted emails, at most 50 entries, never null or empty
     * @return the accounts that exist plus the submitted values that match none
     * @throws net.devguard.auth.infra.exception.AuthException
     *         if the list is empty or contains more than 50 entries
     * @throws net.devguard.auth.infra.exception.RateLimitedException
     *         if the caller exceeded the configured rate
     */
    UserLookupResult lookupByEmails(List<String> emails);
}
