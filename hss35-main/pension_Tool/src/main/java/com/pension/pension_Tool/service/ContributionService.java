//ContributionService defines the method for handling user pension contribution requests.
package com.pension.pension_Tool.service;
import java.math.BigDecimal; 

public interface ContributionService {
    String requestContribution(String userEmail, String schemeType, BigDecimal amount);
}
