package com.catalyst.application.error;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(Long applicationId) {
        super("Application not found: " + applicationId);
    }
}
