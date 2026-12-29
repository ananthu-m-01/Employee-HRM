package com.employeehrm.exception;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what) {
        super(what + " no longer exists.");
    }
}
