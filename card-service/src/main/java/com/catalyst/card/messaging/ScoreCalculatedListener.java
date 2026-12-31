package com.catalyst.card.messaging;

import com.catalyst.card.model.ScoreCalculatedMessage;
import com.catalyst.card.service.CardDecisionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ScoreCalculatedListener {

    private final ObjectMapper objectMapper;
    private final CardDecisionService cardDecisionService;

    public ScoreCalculatedListener(ObjectMapper objectMapper, CardDecisionService cardDecisionService) {
        this.objectMapper = objectMapper;
        this.cardDecisionService = cardDecisionService;
    }

    @KafkaListener(
            topics = "${app.kafka.score-calculated-topic:score-calculated}",
            groupId = "${spring.kafka.consumer.group-id:card-service}")
    public void onMessage(String payload) {
        try {
            cardDecisionService.process(objectMapper.readValue(payload, ScoreCalculatedMessage.class));
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid score-calculated message JSON", exception);
        }
    }
}
