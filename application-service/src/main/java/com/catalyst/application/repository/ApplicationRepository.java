package com.catalyst.application.repository;

import com.catalyst.application.domain.Application;
import com.catalyst.application.domain.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByCustomer_DocumentNumberAndStatusIn(String documentNumber, Collection<ApplicationStatus> statuses);
}
