package com.catalyst.application.error;

public class DuplicateApplicationException extends RuntimeException {

    public DuplicateApplicationException() {
        super("An active application already exists for this document number");
    }
}
