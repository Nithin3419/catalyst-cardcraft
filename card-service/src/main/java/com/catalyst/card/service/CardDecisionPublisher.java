package com.catalyst.card.service;

import com.catalyst.card.model.CardDecisionMessage;

public interface CardDecisionPublisher {
    void publish(CardDecisionMessage message);
}
