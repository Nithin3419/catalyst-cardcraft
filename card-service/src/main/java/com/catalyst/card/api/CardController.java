package com.catalyst.card.api;

import com.catalyst.card.model.CardResponse;
import com.catalyst.card.service.CardLookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/cards")
@Tag(name = "Cards")
public class CardController {

    private final CardLookupService cardLookupService;

    public CardController(CardLookupService cardLookupService) {
        this.cardLookupService = cardLookupService;
    }

    @GetMapping("/by-application/{applicationId}")
    @Operation(summary = "Retrieve the issued card and its first-time PIN once")
    public CardResponse getByApplicationId(@PathVariable @Positive long applicationId) {
        return cardLookupService.getByApplicationId(applicationId);
    }
}
