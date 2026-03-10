package com.pension.pension_Tool.repository;

import com.pension.pension_Tool.entity.Contribution;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContributionRepository extends MongoRepository<Contribution, String> {

    // Fetch all contributions by user email
    List<Contribution> findByUserEmail(String email);

    // Fetch all contributions for a specific employer
    List<Contribution> findByEmployerName(String employerName);

    // Fetch by user + employer
    List<Contribution> findByUserEmailAndEmployerName(String email, String employerName);
}
