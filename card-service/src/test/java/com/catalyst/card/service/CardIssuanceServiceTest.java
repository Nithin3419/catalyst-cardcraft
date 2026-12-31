package com.catalyst.card.service;

import com.catalyst.card.model.CardDetails;
import com.catalyst.card.model.ScoreCalculatedMessage;
import com.catalyst.card.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CardIssuanceServiceTest {

    private CardRepository cardRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private CardIssuanceService service;

    @BeforeEach
    void setUp() {
        cardRepository = mock(CardRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        service = new CardIssuanceService(cardRepository, passwordEncoder);
        when(cardRepository.findByApplicationId(41L)).thenReturn(Optional.empty());
    }

    @Test
    void createsUniqueFormatCardAndStoresBcryptAndTemporaryPin() {
        when(cardRepository.insertIfAbsent(
                eq(41L), anyString(), eq("GOLD"), eq(new BigDecimal("20000")),
                eq("DOC123"), anyString(), anyString())).thenReturn(true);

        service.ensureCardExists(
                new ScoreCalculatedMessage(41L, "DOC123", 400),
                "GOLD",
                new BigDecimal("20000"));

        org.mockito.ArgumentCaptor<String> cardNumber = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> pinHash = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> tempPin = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(cardRepository).insertIfAbsent(
                eq(41L), cardNumber.capture(), eq("GOLD"), eq(new BigDecimal("20000")),
                eq("DOC123"), pinHash.capture(), tempPin.capture());

        assertThat(cardNumber.getValue()).matches("\\d{16}");
        assertThat(tempPin.getValue()).matches("\\d{4}");
        assertThat(passwordEncoder.matches(tempPin.getValue(), pinHash.getValue())).isTrue();
    }

    @Test
    void redeliveredScoreDoesNotCreateAnotherCard() {
        when(cardRepository.findByApplicationId(41L))
                .thenReturn(Optional.of(new CardDetails(9L, 41L, "1234567890123456", null)));

        service.ensureCardExists(
                new ScoreCalculatedMessage(41L, "DOC123", 400),
                "GOLD",
                new BigDecimal("20000"));

        verify(cardRepository, never()).insertIfAbsent(
                eq(41L), anyString(), eq("GOLD"), eq(new BigDecimal("20000")),
                eq("DOC123"), anyString(), anyString());
    }
}
