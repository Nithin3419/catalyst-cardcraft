package com.catalyst.card.repository;

import com.catalyst.card.model.CardDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class CardRepository {

    private static final RowMapper<CardDetails> CARD_ROW_MAPPER = (resultSet, rowNumber) ->
            new CardDetails(
                    resultSet.getLong("id"),
                    resultSet.getLong("application_id"),
                    resultSet.getString("card_number"),
                    resultSet.getString("temp_pin"));

    private final JdbcTemplate jdbcTemplate;

    public CardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<CardDetails> findByApplicationId(long applicationId) {
        List<CardDetails> cards = jdbcTemplate.query(
                "SELECT id, application_id, card_number, temp_pin FROM cards WHERE application_id = ?",
                CARD_ROW_MAPPER,
                applicationId);
        return cards.stream().findFirst();
    }

    public boolean insertIfAbsent(
            long applicationId,
            String cardNumber,
            String cardType,
            BigDecimal creditLimit,
            String documentNumber,
            String pinHash,
            String tempPin) {
        List<Long> insertedIds = jdbcTemplate.query(
                """
                INSERT INTO cards
                    (application_id, card_number, card_type, credit_limit, document_number, pin_hash, temp_pin)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                RETURNING id
                """,
                (resultSet, rowNumber) -> resultSet.getLong("id"),
                applicationId,
                cardNumber,
                cardType,
                creditLimit,
                documentNumber,
                pinHash,
                tempPin);
        return !insertedIds.isEmpty();
    }

    @Transactional
    public Optional<CardDetails> consumeTempPin(long applicationId) {
        List<CardDetails> cards = jdbcTemplate.query(
                """
                SELECT id, application_id, card_number, temp_pin
                FROM cards
                WHERE application_id = ?
                FOR UPDATE
                """,
                CARD_ROW_MAPPER,
                applicationId);
        return cards.stream()
                .filter(card -> card.tempPin() != null)
                .findFirst()
                .map(card -> {
                    jdbcTemplate.update("UPDATE cards SET temp_pin = NULL WHERE id = ?", card.id());
                    return card;
                });
    }
}
