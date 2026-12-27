package net.devguard.auth.infra.exception;

/**
 * Thrown when a caller exceeds the configured request rate.
 *
 * Mapped to HTTP 429 by the global exception handler (app layer).
 */
public class RateLimitedException extends AuthException {

    private final long retryAfterSeconds;

    public RateLimitedException(String message, long retryAfterSeconds) {
        super(message, "RATE_LIMITED");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** Seconds the caller should wait before retrying (value for Retry-After). */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
