//ContributionServiceImpl handles saving new pension contribution requests submitted by users.
package com.pension.pension_Tool.service.impl;
import com.pension.pension_Tool.entity.ContributionRequest;
import com.pension.pension_Tool.repository.ContributionRequestRepository;
import com.pension.pension_Tool.service.ContributionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal; 
import java.math.RoundingMode; 

@Service
public class ContributionServiceImpl implements ContributionService {

    @Autowired
    private ContributionRequestRepository contributionRequestRepository;

    //Save a new contribution request submitted by a user
    @Override
    public String requestContribution(String userEmail, String schemeType, BigDecimal amount) { 
        //Create and round amount to 2 decimal places
        ContributionRequest request = new ContributionRequest(
            userEmail,
            schemeType,
            amount.setScale(2, RoundingMode.HALF_UP) 
        );
         //Save request to MongoDB
        contributionRequestRepository.save(request);
        return "Contribution request submitted successfully.";
    }
}
