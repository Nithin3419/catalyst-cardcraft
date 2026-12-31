package com.catalyst.application.kafka;

import com.catalyst.application.domain.Application;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;

@Component
public class ApplicationKafkaPublisher {

    private static final String TOPIC = "application-submitted";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public ApplicationKafkaPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(Application application) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(new ApplicationSubmittedMessage(
                    application.getId(),
                    application.getCustomer().getDocumentNumber(),
                    application.getAnnualSalary(),
                    application.getExistingCardCount()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize application-submitted message", exception);
        }

        try {
            kafkaTemplate.send(TOPIC, payload).get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new KafkaPublishException("Interrupted while publishing application-submitted message", exception);
        } catch (ExecutionException exception) {
            throw new KafkaPublishException("Could not publish application-submitted message", exception.getCause());
        }
    }

    private record ApplicationSubmittedMessage(
            Long applicationId,
            String documentNumber,
            java.math.BigDecimal annualSalary,
            Integer existingCardCount) {
    }

    private static class KafkaPublishException extends RuntimeException {

        private KafkaPublishException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
