package com.catalyst.card.service;

import com.catalyst.card.model.CardDecisionMessage;
import com.catalyst.card.model.ScoreCalculatedMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CardDecisionServiceTest {

    private CardIssuanceService cardIssuanceService;
    private CardDecisionPublisher cardDecisionPublisher;
    private CardDecisionService service;

    @BeforeEach
    void setUp() {
        cardIssuanceService = mock(CardIssuanceService.class);
        cardDecisionPublisher = mock(CardDecisionPublisher.class);
        service = new CardDecisionService(cardIssuanceService, cardDecisionPublisher);
    }

    @Test
    void mapsEveryScoreTierAndPublishesDecision() {
        assertDecision(149, "DOCUMENTS_REQUIRED", null, null);
        assertDecision(150, "APPROVED", "VISA", "10000");
        assertDecision(299, "APPROVED", "VISA", "10000");
        assertDecision(300, "APPROVED", "GOLD", "20000");
        assertDecision(499, "APPROVED", "GOLD", "20000");
        assertDecision(500, "APPROVED", "PLATINUM", "40000");
    }

    @Test
    void doesNotIssueCardWhenDocumentsAreRequired() {
        service.process(new ScoreCalculatedMessage(17L, "ABC123", 149));

        verifyNoInteractions(cardIssuanceService);
        verify(cardDecisionPublisher).publish(new CardDecisionMessage(
                17L, 149, "DOCUMENTS_REQUIRED", null, null));
    }

    private void assertDecision(int score, String status, String cardType, String limit) {
        reset(cardIssuanceService, cardDecisionPublisher);
        org.mockito.ArgumentCaptor<CardDecisionMessage> decision =
                org.mockito.ArgumentCaptor.forClass(CardDecisionMessage.class);

        service.process(new ScoreCalculatedMessage(17L, "ABC123", score));

        verify(cardDecisionPublisher).publish(decision.capture());
        CardDecisionMessage published = decision.getValue();
        assertThat(published.applicationId()).isEqualTo(17L);
        assertThat(published.score()).isEqualTo(score);
        assertThat(published.status()).isEqualTo(status);
        assertThat(published.cardType()).isEqualTo(cardType);
        assertThat(published.creditLimit()).isEqualTo(limit == null ? null : new BigDecimal(limit));
        if (cardType == null) {
            verifyNoInteractions(cardIssuanceService);
        } else {
            verify(cardIssuanceService).ensureCardExists(
                    new ScoreCalculatedMessage(17L, "ABC123", score),
                    cardType,
                    new BigDecimal(limit));
        }
    }
}
