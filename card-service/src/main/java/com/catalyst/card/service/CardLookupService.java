package com.catalyst.card.service;

import com.catalyst.card.model.CardDetails;
import com.catalyst.card.model.CardResponse;
import com.catalyst.card.repository.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardLookupService {

    private final CardRepository cardRepository;

    public CardLookupService(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @Transactional
    public CardResponse getByApplicationId(long applicationId) {
        return cardRepository.consumeTempPin(applicationId)
                .map(card -> new CardResponse(card.cardNumber(), card.tempPin()))
                .orElseGet(() -> cardRepository.findByApplicationId(applicationId)
                        .map(card -> new CardResponse(mask(card.cardNumber()), null))
                        .orElseThrow(() -> new CardNotFoundException(applicationId)));
    }

    private String mask(String cardNumber) {
        return "*".repeat(cardNumber.length() - 4) + cardNumber.substring(cardNumber.length() - 4);
    }
}
