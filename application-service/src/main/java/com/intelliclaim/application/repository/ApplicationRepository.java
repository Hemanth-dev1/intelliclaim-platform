package com.intelliclaim.application.repository;

import com.intelliclaim.application.model.LoanApplication;
import com.intelliclaim.application.model.LoanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApplicationRepository extends JpaRepository<LoanApplication, Long> {

    Page<LoanApplication> findByCustomerId(Long customerId, Pageable pageable);

    List<LoanApplication> findByStatus(LoanStatus status);

    long countByCustomerId(Long customerId);
}
