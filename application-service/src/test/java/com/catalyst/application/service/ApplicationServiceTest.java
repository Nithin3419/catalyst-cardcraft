package com.catalyst.application.service;

import com.catalyst.application.domain.Application;
import com.catalyst.application.domain.ApplicationStatus;
import com.catalyst.application.domain.CardType;
import com.catalyst.application.domain.Customer;
import com.catalyst.application.domain.DocumentType;
import com.catalyst.application.dto.CardDecidedEvent;
import com.catalyst.application.dto.CreateApplicationRequest;
import com.catalyst.application.error.DuplicateApplicationException;
import com.catalyst.application.error.ResourceNotFoundException;
import com.catalyst.application.kafka.ApplicationKafkaPublisher;
import com.catalyst.application.repository.ApplicationRepository;
import com.catalyst.application.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private ApplicationKafkaPublisher kafkaPublisher;
    @InjectMocks
    private ApplicationService applicationService;

    private CreateApplicationRequest request;

    @BeforeEach
    void setUp() {
        request = new CreateApplicationRequest(
                "Alex Customer",
                "alex@example.com",
                "1234567890",
                DocumentType.NATIONAL_ID,
                "AB123456",
                "Example Employer",
                new BigDecimal("75000"),
                1);
    }

    @Test
    void createsApplicationWithNewCustomer() {
        when(customerRepository.findByDocumentNumber(request.documentNumber())).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> {
            Application application = invocation.getArgument(0);
            application.setId(42L);
            return application;
        });

        var response = applicationService.create(request);

        assertEquals(42L, response.applicationId());
        assertEquals(ApplicationStatus.PENDING, response.status());
        verify(customerRepository).save(any(Customer.class));
        verify(kafkaPublisher).publish(any(Application.class));
    }

    @Test
    void reusesExistingCustomer() {
        Customer customer = new Customer();
        customer.setDocumentNumber(request.documentNumber());
        when(customerRepository.findByDocumentNumber(request.documentNumber())).thenReturn(Optional.of(customer));
        when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> {
            Application application = invocation.getArgument(0);
            application.setId(43L);
            return application;
        });

        applicationService.create(request);

        verify(customerRepository, never()).save(any(Customer.class));
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void blocksDuplicateActiveApplication() {
        when(applicationRepository.existsByCustomer_DocumentNumberAndStatusIn(eq(request.documentNumber()), anyCollection()))
                .thenReturn(true);

        assertThrows(DuplicateApplicationException.class, () -> applicationService.create(request));

        verify(customerRepository, never()).findByDocumentNumber(any());
        verify(kafkaPublisher, never()).publish(any());
    }

    @Test
    void throwsWhenApplicationIsNotFound() {
        when(applicationRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> applicationService.get(404L));
    }

    @Test
    void appliesCardDecisionToApplication() {
        Application application = new Application();
        application.setId(42L);
        CardDecidedEvent decision = new CardDecidedEvent(
                42L, 720, ApplicationStatus.APPROVED, CardType.GOLD, new BigDecimal("12000"));
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(application));
        when(applicationRepository.save(application)).thenReturn(application);

        applicationService.applyDecision(decision);

        assertEquals(720, application.getScore());
        assertEquals(ApplicationStatus.APPROVED, application.getStatus());
        assertEquals(CardType.GOLD, application.getCardType());
        assertEquals(new BigDecimal("12000"), application.getCreditLimit());
        verify(applicationRepository).save(application);
    }
}
