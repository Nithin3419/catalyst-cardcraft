package com.catalyst.card.service;

import com.catalyst.card.model.CardDecisionMessage;
import com.catalyst.card.model.ScoreCalculatedMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class CardDecisionService {

    private static final BigDecimal PLATINUM_LIMIT = new BigDecimal("40000");
    private static final BigDecimal GOLD_LIMIT = new BigDecimal("20000");
    private static final BigDecimal VISA_LIMIT = new BigDecimal("10000");

    private final CardIssuanceService cardIssuanceService;
    private final CardDecisionPublisher cardDecisionPublisher;

    public CardDecisionService(
            CardIssuanceService cardIssuanceService,
            CardDecisionPublisher cardDecisionPublisher) {
        this.cardIssuanceService = cardIssuanceService;
        this.cardDecisionPublisher = cardDecisionPublisher;
    }

    public void process(ScoreCalculatedMessage message) {
        validate(message);
        Decision decision = decisionFor(message.score());

        if (decision.cardType() != null) {
            cardIssuanceService.ensureCardExists(message, decision.cardType(), decision.creditLimit());
        }

        cardDecisionPublisher.publish(new CardDecisionMessage(
                message.applicationId(),
                message.score(),
                decision.status(),
                decision.cardType(),
                decision.creditLimit()));
    }

    private Decision decisionFor(int score) {
        if (score >= 500) {
            return new Decision("APPROVED", "PLATINUM", PLATINUM_LIMIT);
        }
        if (score >= 300) {
            return new Decision("APPROVED", "GOLD", GOLD_LIMIT);
        }
        if (score >= 150) {
            return new Decision("APPROVED", "VISA", VISA_LIMIT);
        }
        return new Decision("DOCUMENTS_REQUIRED", null, null);
    }

    private void validate(ScoreCalculatedMessage message) {
        if (message == null
                || message.applicationId() == null
                || message.applicationId() <= 0
                || message.score() == null
                || message.documentNumber() == null
                || !message.documentNumber().matches("[A-Za-z0-9]{6,20}")) {
            throw new IllegalArgumentException("Invalid score-calculated message");
        }
    }

    private record Decision(String status, String cardType, BigDecimal creditLimit) {
    }
}
