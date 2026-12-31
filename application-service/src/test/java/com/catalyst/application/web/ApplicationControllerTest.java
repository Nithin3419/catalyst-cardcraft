package com.catalyst.application.web;

import com.catalyst.application.domain.ApplicationStatus;
import com.catalyst.application.domain.DocumentType;
import com.catalyst.application.dto.ApplicationCreatedResponse;
import com.catalyst.application.dto.ApplicationResponse;
import com.catalyst.application.dto.CreateApplicationRequest;
import com.catalyst.application.error.DuplicateApplicationException;
import com.catalyst.application.error.ResourceNotFoundException;
import com.catalyst.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationController.class)
@Import(com.catalyst.application.error.GlobalExceptionHandler.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private ApplicationService applicationService;

    @Test
    void returnsCreatedForValidPost() throws Exception {
        when(applicationService.create(any(CreateApplicationRequest.class)))
                .thenReturn(new ApplicationCreatedResponse(12L, ApplicationStatus.PENDING));

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value(12))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void returnsFieldErrorsForInvalidInput() throws Exception {
        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest().replace("\"fullName\":\"Alex Customer\"", "\"fullName\":\"\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("fullName"))
                .andExpect(jsonPath("$.fieldErrors[0].message").isNotEmpty());
    }

    @Test
    void returnsConflictForDuplicateApplication() throws Exception {
        when(applicationService.create(any(CreateApplicationRequest.class)))
                .thenThrow(new DuplicateApplicationException());

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_APPLICATION"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void returnsNotFoundForUnknownApplication() throws Exception {
        when(applicationService.get(999L)).thenThrow(new ResourceNotFoundException(999L));

        mockMvc.perform(get("/applications/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    private String validRequest() throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(new CreateApplicationRequest(
                "Alex Customer",
                "alex@example.com",
                "1234567890",
                DocumentType.NATIONAL_ID,
                "AB123456",
                "Example Employer",
                new BigDecimal("75000"),
                1));
    }
}
