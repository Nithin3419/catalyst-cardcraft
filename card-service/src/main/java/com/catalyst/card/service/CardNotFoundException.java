package com.catalyst.card.service;

public class CardNotFoundException extends RuntimeException {

    public CardNotFoundException(long applicationId) {
        super("No card found for application " + applicationId);
    }
}
