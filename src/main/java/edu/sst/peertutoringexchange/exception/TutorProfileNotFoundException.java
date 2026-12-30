package edu.sst.peertutoringexchange.exception;

/**
 * Thrown when a requested TutorProfile (or offering owner profile) cannot be found.
 */
public class TutorProfileNotFoundException extends RuntimeException {

    public TutorProfileNotFoundException(String message) {
        super(message);
    }

    public TutorProfileNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
