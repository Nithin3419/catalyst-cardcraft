package com.catalyst.application.kafka;

import com.catalyst.application.domain.Application;
import com.catalyst.application.domain.Customer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApplicationKafkaPublisherTest {

    @Test
    void publishesContractJsonAndWaitsForAcknowledgement() throws Exception {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(eq("application-submitted"), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        Customer customer = new Customer();
        customer.setDocumentNumber("AB123456");
        Application application = new Application();
        application.setId(21L);
        application.setCustomer(customer);
        application.setAnnualSalary(new BigDecimal("75000"));
        application.setExistingCardCount(2);

        new ApplicationKafkaPublisher(kafkaTemplate, new ObjectMapper()).publish(application);

        var payloadCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("application-submitted"), payloadCaptor.capture());
        JsonNode payload = new ObjectMapper().readTree(payloadCaptor.getValue());
        assertEquals(4, payload.size());
        assertEquals(21L, payload.get("applicationId").asLong());
        assertEquals("AB123456", payload.get("documentNumber").asText());
        assertEquals(0, new BigDecimal("75000").compareTo(payload.get("annualSalary").decimalValue()));
        assertEquals(2, payload.get("existingCardCount").asInt());
    }
}
