package com.catalyst.card.model;

import java.math.BigDecimal;

public record CardDecisionMessage(
        Long applicationId,
        Integer score,
        String status,
        String cardType,
        BigDecimal creditLimit) {
}
