package org.delcom.ifs25030springbootartchallenge.domain.exception;

/** Kegagalan saat membuat prompt (AI atau generator lain). */
public class GenerationException extends DomainException {
    public GenerationException(String message) {
        super(message);
    }

    public GenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
