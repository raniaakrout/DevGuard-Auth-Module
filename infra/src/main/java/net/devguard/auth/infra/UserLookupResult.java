package net.devguard.auth.infra;

import java.util.List;

/**
 * Neutral result of a batch email lookup (POST /api/users/lookup).
 *
 * Part of the Infra layer - shared domain model.
 * Keeps the web layer independent of any storage or framework type.
 *
 * @param users    accounts that exist, in the order they were requested
 * @param notFound submitted values (trimmed, deduplicated, first occurrence
 *                 wins) that match no account
 */
public record UserLookupResult(List<User> users, List<String> notFound) {
}
