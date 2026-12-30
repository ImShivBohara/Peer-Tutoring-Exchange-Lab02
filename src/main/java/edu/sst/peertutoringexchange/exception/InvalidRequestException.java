package edu.sst.peertutoringexchange.exception;

/**
 * Thrown when service-layer validation detects invalid request data.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }

    public InvalidRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
