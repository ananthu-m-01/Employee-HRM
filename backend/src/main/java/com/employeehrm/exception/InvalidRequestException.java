package com.employeehrm.exception;

import java.util.Map;

/** The request breaks a rule. Holds one message per field, for showing next to it. */
public class InvalidRequestException extends RuntimeException {
    private final transient Map<String, String> errors;

    public InvalidRequestException(Map<String, String> errors) {
        super(errors.values().iterator().next());
        this.errors = errors;
    }

    public InvalidRequestException(String field, String message) {
        this(Map.of(field, message));
    }

    public Map<String, String> errors() {
        return errors;
    }
}
