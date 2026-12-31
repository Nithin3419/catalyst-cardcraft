package com.catalyst.application.dto;

import com.catalyst.application.domain.ApplicationStatus;

public record ApplicationCreatedResponse(Long applicationId, ApplicationStatus status) {
}
