package patterns.lia.exceptions;

/**
 * Thrown when nobody is logged in or the user's role is not allowed to do the action.
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException() {
        super("error.access.denied");
    }
}
