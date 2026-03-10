//ContributionRequestRepository provides MongoDB access methods for managing pension contribution requests.
package com.pension.pension_Tool.repository;
import com.pension.pension_Tool.entity.ContributionRequest;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContributionRequestRepository extends MongoRepository<ContributionRequest, String> {

    //Get all requests made by a specific user
    List<ContributionRequest> findByUserEmail(String userEmail);

     //Get all requests with a specific status (e.g., "Pending", "Approved", "Rejected")
    List<ContributionRequest> findByStatus(String status);

    //Get the most recent request (any status) for a user
    Optional<ContributionRequest> findFirstByUserEmailOrderByCreatedAtDesc(String email);

    //Get the latest approved request for a user (used in Admin actions)
    ContributionRequest findTopByUserEmailAndStatusOrderByCreatedAtDesc(String userEmail, String status);
    
    //Get all requests by user with a specific status
    List<ContributionRequest> findByUserEmailAndStatus(String userEmail, String status);

    
}
