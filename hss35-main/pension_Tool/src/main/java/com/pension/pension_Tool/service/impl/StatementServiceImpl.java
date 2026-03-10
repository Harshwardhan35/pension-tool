//StatementServiceImpl handles saving user pension statements and retrieving contribution history and totals.
package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.entity.Statement;
import com.pension.pension_Tool.repository.StatementRepository;
import com.pension.pension_Tool.service.StatementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class StatementServiceImpl implements StatementService {

    @Autowired
    private StatementRepository statementRepository;

    // Save a new pension statement for the user
    @Override
    public void saveStatement(String userEmail, String message, double amount) {
        Statement statement = new Statement();
        statement.setUserEmail(userEmail);
        statement.setMessage(message);
        statement.setAmount(amount);
        statement.setTimestamp(new Date());

        statementRepository.save(statement); // Save to MongoDB
    }

    // Requires this Spring Data method on the repository:
    // boolean existsByUserEmailAndMessageAndAmountAndTimestampBetween(String userEmail, String message, double amount, Date from, Date to);
    @Override 
    public boolean exists(String userEmail, String message, double amount, Date from, Date to) {
        return statementRepository
                .existsByUserEmailAndMessageAndAmountAndTimestampBetween(userEmail, message, amount, from, to);
    }

    // Retrieve all statements for a user, ordered by latest first
    @Override
    public List<Statement> getStatementsByUserEmail(String userEmail) {
        return statementRepository.findByUserEmailOrderByTimestampDesc(userEmail);
    }

    // Calculate total contribution amount for a user
    @Override
    public double getTotalContribution(String userEmail) {
        List<Statement> statements = statementRepository.findByUserEmail(userEmail);
        return statements.stream()
                .mapToDouble(Statement::getAmount) // Extract each amount
                .sum(); // Sum all amounts
    }
}
