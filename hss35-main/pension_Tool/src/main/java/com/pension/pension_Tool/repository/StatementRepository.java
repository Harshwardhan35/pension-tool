//StatementRepository provides MongoDB access methods for retrieving pension statements by user.
package com.pension.pension_Tool.repository;

import com.pension.pension_Tool.entity.Statement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Date;
import java.util.List;

public interface StatementRepository extends MongoRepository<Statement, String> {

    // Get all statements for a user, sorted by newest first
    List<Statement> findByUserEmailOrderByTimestampDesc(String userEmail);

    // Get all statements for a user (no sorting)
    List<Statement> findByUserEmail(String userEmail);

    //Idempotency helper used to avoid duplicate rows within a short time window
    boolean existsByUserEmailAndMessageAndAmountAndTimestampBetween(
            String userEmail,
            String message,
            double amount,
            Date from,
            Date to
    );
}
