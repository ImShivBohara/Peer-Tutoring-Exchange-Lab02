package edu.sst.peertutoringexchange.exception;

/**
 * Thrown when a tutor contact email conflicts with an existing profile (case-insensitive).
 */
public class DuplicateTutorProfileEmailException extends RuntimeException {

    public DuplicateTutorProfileEmailException(String message) {
        super(message);
    }

    public DuplicateTutorProfileEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
