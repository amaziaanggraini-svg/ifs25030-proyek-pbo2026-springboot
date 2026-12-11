package org.delcom.ifs25030springbootartchallenge.domain.exception;

/**
 * Checked exception dasar untuk hierarki domain model aplikasi Art Challenge.
 */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
