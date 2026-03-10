// User represents a registered user in the pension tool system,
// storing personal, pension, employer (for workplace pension), and login-related details.

package com.pension.pension_Tool.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DBRef;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Document(collection = "users") // MongoDB collection name: users
public class User {

    @Id
    private String id;
    private String fullName;
    private String workStartDate;
    private String retirementDate;
    private String email;
    private String pensionSchemeType;
    private String password;

    // Annual salary (immutable reference for calculations)
    private double salary;

    // Contribution rates
    private Double personalPensionRate;
    private Double monthlyContribution;
    private Double projectedSavingsAtRetirement;

    // Role handling (default USER, can be ADMIN)
    private String role = "USER";

    private boolean emailVerified = false;
    private String contributionStatus;

    // Salary change tracking
    private List<SalaryEntry> salaryHistory = new ArrayList<>();

    // ====== EMPLOYER FIELDS ======

    private String employerId; // MongoDB ObjectId of Employer; null for non-workplace

    // Employers linked to this user (Workplace Pension case)
    // Using DBRef for relational mapping in MongoDB
    // (You can keep historical employers here if you switch employers later)
    @DBRef
    private List<Employer> employers = new ArrayList<>();

    // ===== Getters & Setters =====

    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }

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

    public Double getMonthlyContribution() {
        return monthlyContribution;
    }
    public void setMonthlyContribution(Double monthlyContribution) {
        this.monthlyContribution = monthlyContribution;
    }

    public Double getProjectedSavingsAtRetirement() {
        return projectedSavingsAtRetirement;
    }
    public void setProjectedSavingsAtRetirement(Double projectedSavingsAtRetirement) {
        this.projectedSavingsAtRetirement = projectedSavingsAtRetirement;
    }

    public String getRole() {
        return role;
    }
    public void setRole(String role) {
        this.role = role;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }
    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getContributionStatus() {
        return contributionStatus;
    }
    public void setContributionStatus(String contributionStatus) {
        this.contributionStatus = contributionStatus;
    }

    public List<SalaryEntry> getSalaryHistory() {
        return salaryHistory;
    }
    public void setSalaryHistory(List<SalaryEntry> salaryHistory) {
        this.salaryHistory = salaryHistory;
    }

    public List<Employer> getEmployers() {
        return employers;
    }
    public void setEmployers(List<Employer> employers) {
        this.employers = employers;
    }

    public String getEmployerId() {
        return employerId;
    }
    public void setEmployerId(String employerId) {
        this.employerId = employerId;
    }

    // ===== Inner class for Salary History =====
    public static class SalaryEntry {
        private double amount;
        private Date updatedAt;

        public SalaryEntry() {}

        public SalaryEntry(double amount, Date updatedAt) {
            this.amount = amount;
            this.updatedAt = updatedAt;
        }

        public double getAmount() {
            return amount;
        }
        public void setAmount(double amount) {
            this.amount = amount;
        }

        public Date getUpdatedAt() {
            return updatedAt;
        }
        public void setUpdatedAt(Date updatedAt) {
            this.updatedAt = updatedAt;
        }
    }
}
