package com.catalyst.card.model;

public record ScoreCalculatedMessage(Long applicationId, String documentNumber, Integer score) {
}
