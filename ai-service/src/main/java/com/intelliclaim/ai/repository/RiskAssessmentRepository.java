package com.intelliclaim.ai.repository;

import com.intelliclaim.ai.model.RiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, Long> {

    Optional<RiskAssessment> findByApplicationId(Long applicationId);

    boolean existsByApplicationId(Long applicationId);
}
