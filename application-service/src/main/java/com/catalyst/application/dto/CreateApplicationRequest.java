package com.catalyst.application.dto;

import com.catalyst.application.domain.DocumentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CreateApplicationRequest(
        @NotBlank String fullName,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "\\d{10}", message = "must be exactly 10 digits") String phone,
        @NotNull DocumentType documentType,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,20}", message = "must be 6-20 letters or digits") String documentNumber,
        @NotBlank String employerName,
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal annualSalary,
        @NotNull @Min(0) Integer existingCardCount) {
}
