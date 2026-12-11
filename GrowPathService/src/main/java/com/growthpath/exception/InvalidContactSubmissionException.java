package com.growthpath.exception;

/** Validation error intended for display by the public form. */
public final class InvalidContactSubmissionException extends RuntimeException {
    private final String field;

    public InvalidContactSubmissionException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** Returns the form field associated with this error. */
    public String field() {
        return field;
    }
}
