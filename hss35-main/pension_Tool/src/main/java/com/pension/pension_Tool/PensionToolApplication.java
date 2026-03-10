// PensionToolApplication is the main entry point of the application and initializes a default admin user at startup.
package com.pension.pension_Tool;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.UserRepository;

@SpringBootApplication(
    exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class,
    }
)
public class PensionToolApplication {

    //Main method to start the Spring Boot application
    public static void main(String[] args) {
        SpringApplication.run(PensionToolApplication.class, args);
    }
    
   //Initializes a default admin user if not already present
    @Bean
    CommandLineRunner initAdmin(UserRepository userRepository, BCryptPasswordEncoder encoder) {
        return args -> {
            if (userRepository.findByEmail("admin@pensiontool.com").isEmpty()) {
                User admin = new User();
                admin.setEmail("admin@pensiontool.com");
                admin.setPassword(encoder.encode("admin123"));
                admin.setRole("ADMIN"); // Assign role
                admin.setEmailVerified(true);
                userRepository.save(admin);
                System.out.println("Admin user created.");
            }
        };
    }
    @Bean
public CommandLineRunner seedEmployers(com.pension.pension_Tool.repository.EmployerRepository repo) {
    return args -> {
        if (repo.count() == 0) {
            repo.save(new com.pension.pension_Tool.entity.Employer(null, "Acme Motors", 3.0, true));
            repo.save(new com.pension.pension_Tool.entity.Employer(null, "Zenith Logistics", 5.0, true));
            repo.save(new com.pension.pension_Tool.entity.Employer(null, "NorthStar Tech", 4.0, true));
            System.out.println("✅ Seeded default employers.");
        }
    };
}

} 