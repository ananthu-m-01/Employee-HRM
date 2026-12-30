package com.employeehrm.exception;

/** Something outside this app that the request needs isn't answering. The message is shown as it is. */
public class UnavailableException extends RuntimeException {
    public UnavailableException(String message) {
        super(message);
    }

    public UnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
