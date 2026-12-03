package patterns.lia.exceptions;

/**
 * Thrown when an email address is already used by another account.
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException() {
        super("validation.email.duplicate");
    }
}
