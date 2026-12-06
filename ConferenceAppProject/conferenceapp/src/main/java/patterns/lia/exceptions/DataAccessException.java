package patterns.lia.exceptions;

/**
 * Thrown by a DAO when a database operation fails.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(Throwable cause) {
        super("error.database", cause);
    }
}
