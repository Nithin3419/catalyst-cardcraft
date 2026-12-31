package com.catalyst.card.service;

import com.catalyst.card.model.ScoreCalculatedMessage;
import com.catalyst.card.repository.CardRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
public class CardIssuanceService {

    private static final int MAX_INSERT_ATTEMPTS = 10;

    private final CardRepository cardRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;

    public CardIssuanceService(CardRepository cardRepository, PasswordEncoder passwordEncoder) {
        this(cardRepository, passwordEncoder, new SecureRandom());
    }

    CardIssuanceService(
            CardRepository cardRepository,
            PasswordEncoder passwordEncoder,
            SecureRandom secureRandom) {
        this.cardRepository = cardRepository;
        this.passwordEncoder = passwordEncoder;
        this.secureRandom = secureRandom;
    }

    public void ensureCardExists(ScoreCalculatedMessage message, String cardType, BigDecimal creditLimit) {
        if (cardRepository.findByApplicationId(message.applicationId()).isPresent()) {
            return;
        }

        for (int attempt = 0; attempt < MAX_INSERT_ATTEMPTS; attempt++) {
            String cardNumber = randomDigits(16);
            String pin = randomDigits(4);
            boolean inserted = cardRepository.insertIfAbsent(
                    message.applicationId(),
                    cardNumber,
                    cardType,
                    creditLimit,
                    message.documentNumber(),
                    passwordEncoder.encode(pin),
                    pin);
            if (inserted || cardRepository.findByApplicationId(message.applicationId()).isPresent()) {
                return;
            }
        }
        throw new IllegalStateException("Could not allocate a unique card number after multiple attempts");
    }

    private String randomDigits(int length) {
        StringBuilder digits = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            digits.append(secureRandom.nextInt(10));
        }
        return digits.toString();
    }
}
