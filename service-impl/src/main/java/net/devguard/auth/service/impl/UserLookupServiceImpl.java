package net.devguard.auth.service.impl;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.dal.api.UserRepository;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.UserLookupResult;
import net.devguard.auth.infra.exception.AuthException;
import net.devguard.auth.infra.exception.RateLimitedException;
import net.devguard.auth.service.api.UserLookupService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Batch email lookup used by other modules (AMI 1) to verify that a member
 * exists before adding it to a team/project.
 *
 * <p>Contract guarantees:</p>
 * <ul>
 *   <li>max 50 emails per call, never null/empty - otherwise {@link AuthException}</li>
 *   <li>trim + case-insensitive matching, duplicates answered once</li>
 *   <li>{@code notFound} echoes the submitted values (trimmed, first occurrence)</li>
 *   <li>a global rate limit protects the endpoint - otherwise {@link RateLimitedException}</li>
 * </ul>
 *
 * <p>Only the neutral {@link UserRepository} contract is used; no storage
 * type leaks into this class.</p>
 */
@Service
@Slf4j
@Transactional(readOnly = true)
public class UserLookupServiceImpl implements UserLookupService {

    /** Maximum number of emails accepted in one call (part of the REST contract). */
    static final int MAX_EMAILS_PER_CALL = 50;

    private final UserRepository userRepository;
    private final RateLimiter rateLimiter;
    private final long retryAfterSeconds;

    public UserLookupServiceImpl(
            UserRepository userRepository,
            @Value("${app.users-lookup.rate-limit.limit:30}") long limitForPeriod,
            @Value("${app.users-lookup.rate-limit.period-seconds:60}") long periodSeconds) {
        this.userRepository = userRepository;
        this.retryAfterSeconds = Math.max(1, periodSeconds);
        this.rateLimiter = RateLimiter.of("usersLookup", RateLimiterConfig.custom()
                .limitForPeriod((int) Math.max(1, limitForPeriod))
                .limitRefreshPeriod(Duration.ofSeconds(this.retryAfterSeconds))
                // No queueing: an excess call is rejected immediately with 429.
                .timeoutDuration(Duration.ZERO)
                .build());
    }

    @Override
    public UserLookupResult lookupByEmails(List<String> emails) {
        if (!rateLimiter.acquirePermission()) {
            log.warn("User lookup rate limit exceeded, rejecting call");
            throw new RateLimitedException("Rate limit exceeded for user lookup", retryAfterSeconds);
        }

        if (emails == null || emails.isEmpty()) {
            throw new AuthException("emails must not be empty", "EMPTY_EMAILS");
        }
        if (emails.size() > MAX_EMAILS_PER_CALL) {
            throw new AuthException(
                    "at most " + MAX_EMAILS_PER_CALL + " emails per call", "TOO_MANY_EMAILS");
        }

        // Trim, lowercase, deduplicate (first occurrence wins), keep the
        // submitted value so notFound can echo it back unchanged.
        List<String> submitted = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String raw : emails) {
            if (raw == null) {
                continue;
            }
            String value = raw.trim();
            if (!seen.add(value.toLowerCase(Locale.ROOT))) {
                continue;
            }
            submitted.add(value);
        }

        // Query only what can match; blank values can never hit an account.
        List<String> query = submitted.stream()
                .filter(v -> !v.isEmpty())
                .map(v -> v.toLowerCase(Locale.ROOT))
                .toList();
        List<User> found = query.isEmpty()
                ? List.of()
                : userRepository.findAllByEmailIn(query);

        // Keyed by lowercased email so DB casing never breaks the match.
        Map<String, User> byEmail = new HashMap<>();
        for (User user : found) {
            byEmail.put(user.getEmail().toLowerCase(Locale.ROOT), user);
        }

        List<User> users = new ArrayList<>();
        List<String> notFound = new ArrayList<>();
        for (String value : submitted) {
            User match = value.isEmpty() ? null : byEmail.get(value.toLowerCase(Locale.ROOT));
            if (match != null) {
                users.add(match);
            } else {
                notFound.add(value);
            }
        }

        log.debug("User lookup: {} requested, {} found, {} not found",
                submitted.size(), users.size(), notFound.size());
        return new UserLookupResult(users, notFound);
    }
}
