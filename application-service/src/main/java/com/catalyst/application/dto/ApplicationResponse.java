package com.catalyst.application.dto;

import com.catalyst.application.domain.ApplicationStatus;
import com.catalyst.application.domain.CardType;

import java.math.BigDecimal;

public record ApplicationResponse(
        Long applicationId,
        ApplicationStatus status,
        Integer score,
        CardType cardType,
        BigDecimal creditLimit) {
}
