package edu.sst.peertutoringexchange.exception;

/**
 * Thrown when a requested TutoringOffer cannot be found.
 */
public class TutoringOfferNotFoundException extends RuntimeException {

    public TutoringOfferNotFoundException(String message) {
        super(message);
    }

    public TutoringOfferNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
