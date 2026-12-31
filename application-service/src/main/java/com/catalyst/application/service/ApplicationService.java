package com.catalyst.application.service;

import com.catalyst.application.domain.Application;
import com.catalyst.application.domain.ApplicationStatus;
import com.catalyst.application.domain.Customer;
import com.catalyst.application.dto.ApplicationCreatedResponse;
import com.catalyst.application.dto.ApplicationResponse;
import com.catalyst.application.dto.CardDecidedEvent;
import com.catalyst.application.dto.CreateApplicationRequest;
import com.catalyst.application.error.DuplicateApplicationException;
import com.catalyst.application.error.ResourceNotFoundException;
import com.catalyst.application.kafka.ApplicationKafkaPublisher;
import com.catalyst.application.repository.ApplicationRepository;
import com.catalyst.application.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApplicationService {

    private static final List<ApplicationStatus> ACTIVE_STATUSES =
            List.of(ApplicationStatus.PENDING, ApplicationStatus.APPROVED);

    private final ApplicationRepository applicationRepository;
    private final CustomerRepository customerRepository;
    private final ApplicationKafkaPublisher kafkaPublisher;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            CustomerRepository customerRepository,
            ApplicationKafkaPublisher kafkaPublisher) {
        this.applicationRepository = applicationRepository;
        this.customerRepository = customerRepository;
        this.kafkaPublisher = kafkaPublisher;
    }

    @Transactional
    public ApplicationCreatedResponse create(CreateApplicationRequest request) {
        if (applicationRepository.existsByCustomer_DocumentNumberAndStatusIn(
                request.documentNumber(), ACTIVE_STATUSES)) {
            throw new DuplicateApplicationException();
        }

        Customer customer = customerRepository.findByDocumentNumber(request.documentNumber())
                .orElseGet(() -> customerRepository.save(newCustomer(request)));

        Application application = new Application();
        application.setCustomer(customer);
        application.setEmployerName(request.employerName());
        application.setAnnualSalary(request.annualSalary());
        application.setExistingCardCount(request.existingCardCount());
        application.setStatus(ApplicationStatus.PENDING);
        application.setCreatedAt(LocalDateTime.now());

        Application saved = applicationRepository.save(application);
        kafkaPublisher.publish(saved);
        return new ApplicationCreatedResponse(saved.getId(), ApplicationStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(applicationId));
        return toResponse(application);
    }

    @Transactional
    public void applyDecision(CardDecidedEvent event) {
        Application application = applicationRepository.findById(event.applicationId())
                .orElseThrow(() -> new ResourceNotFoundException(event.applicationId()));
        application.setScore(event.score());
        application.setStatus(event.status());
        application.setCardType(event.cardType());
        application.setCreditLimit(event.creditLimit());
        applicationRepository.save(application);
    }

    private Customer newCustomer(CreateApplicationRequest request) {
        Customer customer = new Customer();
        customer.setFullName(request.fullName());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());
        customer.setDocumentType(request.documentType());
        customer.setDocumentNumber(request.documentNumber());
        return customer;
    }

    private ApplicationResponse toResponse(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getStatus(),
                application.getScore(),
                application.getCardType(),
                application.getCreditLimit());
    }
}
