package com.catalyst.application.web;

import com.catalyst.application.dto.ApplicationCreatedResponse;
import com.catalyst.application.dto.ApplicationResponse;
import com.catalyst.application.dto.CreateApplicationRequest;
import com.catalyst.application.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationCreatedResponse create(@Valid @RequestBody CreateApplicationRequest request) {
        return applicationService.create(request);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable("id") Long applicationId) {
        return applicationService.get(applicationId);
    }
}
