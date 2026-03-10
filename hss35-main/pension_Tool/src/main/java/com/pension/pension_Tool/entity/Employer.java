// Employer represents a company that contributes to a user's workplace pension.
package com.pension.pension_Tool.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;      
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.*;                     

@Document(collection = "employers")
public class Employer {

    @Id
    private String id;

    @Indexed(unique = true)                                   
    @NotBlank(message = "Employer name is required")          
    private String name;                // Employer name

    @PositiveOrZero(message = "Rate must be >= 0")            
    @Max(value = 100, message = "Rate must be <= 100")       
    private double employerRatePercent; // e.g. 3.0 = 3% of salary

    @Indexed                                                  
    private boolean active = true;      // Flag to enable/disable employer

    // ===== Constructors =====
    public Employer() {}

    public Employer(String id, String name, double employerRatePercent, boolean active) {
        this.id = id;
        this.name = name;
        this.employerRatePercent = employerRatePercent;
        this.active = active;
    }

    // ===== Getters & Setters =====
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public double getEmployerRatePercent() {
        return employerRatePercent;
    }
    public void setEmployerRatePercent(double employerRatePercent) {
        this.employerRatePercent = employerRatePercent;
    }

    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }

    //Convenience factory for simple seeding
    public static Employer of(String name, double ratePercent) {
        Employer e = new Employer();
        e.setName(name);
        e.setEmployerRatePercent(ratePercent);
        e.setActive(true);
        return e;
    }
}
