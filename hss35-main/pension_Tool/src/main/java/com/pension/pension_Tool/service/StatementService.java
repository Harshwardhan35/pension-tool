// StatementService defines methods to save and retrieve user pension contribution statements and totals.
package com.pension.pension_Tool.service;

import com.pension.pension_Tool.entity.Statement;

import java.util.Date;        
import java.util.List;

public interface StatementService {

    void saveStatement(String userEmail, String message, double amount);

    // Get all statements for a specific user
    List<Statement> getStatementsByUserEmail(String userEmail);

    // Calculate the total contribution amount for a user
    double getTotalContribution(String userEmail);

    //      already exists within a time window (e.g., last minute) to avoid duplicates.
    boolean exists(String userEmail, String message, double amount, Date from, Date to);  
}
