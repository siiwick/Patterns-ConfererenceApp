package patterns.lia.exceptions;

/**
 * Thrown when input breaks a rule. The message is a bundle key and the args fill in its values.
 */
public class ValidationException extends RuntimeException {

    private final Object[] args;

    public ValidationException(String messageKey, Object... args) {
        super(messageKey);
        this.args = args;
    }

    public Object[] getArgs() {
        return args;
    }
}
