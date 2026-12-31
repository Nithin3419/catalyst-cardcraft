package com.catalyst.card.model;

public record CardDetails(
        Long id,
        Long applicationId,
        String cardNumber,
        String tempPin) {
}
