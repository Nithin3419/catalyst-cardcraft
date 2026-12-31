package com.catalyst.application.dto;

import com.catalyst.application.domain.ApplicationStatus;
import com.catalyst.application.domain.CardType;

import java.math.BigDecimal;

public record CardDecidedEvent(
        Long applicationId,
        Integer score,
        ApplicationStatus status,
        CardType cardType,
        BigDecimal creditLimit) {
}
