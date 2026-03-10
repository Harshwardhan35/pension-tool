//UserRepository provides MongoDB access methods for storing and retrieving user data.
package com.pension.pension_Tool.repository;
import com.pension.pension_Tool.entity.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {

    //Find a user by their email address (used for login, profile)
    Optional<User> findByEmail(String email);  
}

