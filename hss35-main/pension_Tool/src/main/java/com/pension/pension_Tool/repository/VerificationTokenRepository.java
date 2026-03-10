//VerificationTokenRepository provides MongoDB methods for managing email verification tokens.
package com.pension.pension_Tool.repository;
import com.pension.pension_Tool.entity.VerificationToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VerificationTokenRepository extends MongoRepository<VerificationToken, String> {
    
    //Find a token by its string value (used during email verification)
    Optional<VerificationToken> findByToken(String token);

    //Delete tokens by user ID (optional cleanup after verification)
    void deleteByUserId(String userId);
}
