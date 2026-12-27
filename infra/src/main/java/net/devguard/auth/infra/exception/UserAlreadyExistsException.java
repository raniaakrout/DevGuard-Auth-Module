package net.devguard.auth.infra.exception;

/**
 * Exception thrown when attempting to register with existing email or username.
 */
public class UserAlreadyExistsException extends AuthException {

    private final String field;

    public UserAlreadyExistsException(String field, String value) {
        super(String.format("User already exists with %s: %s", field, value), "USER_ALREADY_EXISTS");
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
