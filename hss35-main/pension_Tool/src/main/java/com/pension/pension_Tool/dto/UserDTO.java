// UserDTO is a data transfer object used to safely send and receive user information between frontend and backend.
package com.pension.pension_Tool.dto;

import com.pension.pension_Tool.entity.User;

// Fields representing user details (excluding sensitive DB-specific properties)
public class UserDTO {
    private String fullName;
    private String workStartDate;
    private String retirementDate;
    private String email;
    private String pensionSchemeType;
    private String password;
    private double salary;
    private Double personalPensionRate;

    
    private String employerId;  // stores Employer._id from MongoDB

    public UserDTO() {}

    public UserDTO(User user) {
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.workStartDate = user.getWorkStartDate();
        this.retirementDate = user.getRetirementDate();
        this.pensionSchemeType = user.getPensionSchemeType();
        this.salary = user.getSalary();
        this.personalPensionRate = user.getPersonalPensionRate();

        
        this.employerId = user.getEmployerId();
    }

    // ===== Getters and Setters =====
    public String getFullName() {
        return fullName;
    }
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getWorkStartDate() {
        return workStartDate;
    }
    public void setWorkStartDate(String workStartDate) {
        this.workStartDate = workStartDate;
    }

    public String getRetirementDate() {
        return retirementDate;
    }
    public void setRetirementDate(String retirementDate) {
        this.retirementDate = retirementDate;
    }

    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }

    public String getPensionSchemeType() {
        return pensionSchemeType;
    }
    public void setPensionSchemeType(String pensionSchemeType) {
        this.pensionSchemeType = pensionSchemeType;
    }

    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }

    public double getSalary() {
        return salary;
    }
    public void setSalary(double salary) {
        this.salary = salary;
    }

    public Double getPersonalPensionRate() {
        return personalPensionRate;
    }
    public void setPersonalPensionRate(Double personalPensionRate) {
        this.personalPensionRate = personalPensionRate;
    }

    
    public String getEmployerId() {
        return employerId;
    }
    public void setEmployerId(String employerId) {
        this.employerId = employerId;
    }
}
