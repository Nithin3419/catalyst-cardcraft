package com.catalyst.application.kafka;

import com.catalyst.application.dto.CardDecidedEvent;
import com.catalyst.application.service.ApplicationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CardDecidedConsumer {

    private final ObjectMapper objectMapper;
    private final ApplicationService applicationService;

    public CardDecidedConsumer(ObjectMapper objectMapper, ApplicationService applicationService) {
        this.objectMapper = objectMapper;
        this.applicationService = applicationService;
    }

    @KafkaListener(topics = "card-decided")
    public void consume(String message) {
        try {
            applicationService.applyDecision(objectMapper.readValue(message, CardDecidedEvent.class));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid card-decided message", exception);
        }
    }
}
