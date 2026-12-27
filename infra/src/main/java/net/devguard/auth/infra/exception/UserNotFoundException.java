package net.devguard.auth.infra.exception;

/**
 * Exception thrown when a user is not found.
 */
public class UserNotFoundException extends AuthException {

    public UserNotFoundException(Long userId) {
        super(String.format("User not found with id: %d", userId), "USER_NOT_FOUND");
    }

    public UserNotFoundException(String field, String value) {
        super(String.format("User not found with %s: %s", field, value), "USER_NOT_FOUND");
    }
}
