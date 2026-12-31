package com.catalyst.card.service;

import com.catalyst.card.model.CardDetails;
import com.catalyst.card.model.CardResponse;
import com.catalyst.card.repository.CardRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CardLookupServiceTest {

    private final CardRepository cardRepository = mock(CardRepository.class);
    private final CardLookupService service = new CardLookupService(cardRepository);

    @Test
    void returnsPinAndFullNumberOnlyWhenTemporaryPinExists() {
        when(cardRepository.consumeTempPin(12L))
                .thenReturn(Optional.of(new CardDetails(3L, 12L, "1234567890123456", "0427")));

        assertThat(service.getByApplicationId(12L))
                .isEqualTo(new CardResponse("1234567890123456", "0427"));
    }

    @Test
    void laterLookupReturnsMaskedNumberAndNullPin() {
        when(cardRepository.consumeTempPin(12L)).thenReturn(Optional.empty());
        when(cardRepository.findByApplicationId(12L))
                .thenReturn(Optional.of(new CardDetails(3L, 12L, "1234567890123456", null)));

        assertThat(service.getByApplicationId(12L))
                .isEqualTo(new CardResponse("************3456", null));
    }

    @Test
    void unknownApplicationReturnsNotFound() {
        when(cardRepository.consumeTempPin(12L)).thenReturn(Optional.empty());
        when(cardRepository.findByApplicationId(12L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByApplicationId(12L))
                .isInstanceOf(CardNotFoundException.class);
    }
}
