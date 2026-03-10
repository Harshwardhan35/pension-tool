// EmployerRepository provides MongoDB CRUD operations for Employer documents.

package com.pension.pension_Tool.repository;

import com.pension.pension_Tool.entity.Employer;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployerRepository extends MongoRepository<Employer, String> {
    //List<Employer> findByActiveTrue();
}
