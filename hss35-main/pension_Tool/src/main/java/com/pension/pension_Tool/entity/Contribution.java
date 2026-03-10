// Contribution represents pension contributions made by a user and their employer (if applicable).
// Stores metadata like contribution type, amounts, and timestamps.

package com.pension.pension_Tool.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DBRef;

import java.math.BigDecimal;
import java.util.Date;

@Document(collection = "contributions") // MongoDB collection: contributions
public class Contribution {

    @Id
    private String id;

    // Link to user making the contribution
    @DBRef
    private User user;

    
    @DBRef
    private Employer employer;

    // Employee’s own contribution
    private BigDecimal employeeContribution;

    // Employer’s contribution (only if workplace pension)
    private BigDecimal employerContribution;

    // Total (employee + employer)
    private BigDecimal totalContribution;

    // Contribution type (Monthly, LumpSum, etc.)
    private String contributionType;

    // Timestamp
    private Date contributedAt = new Date();

    //Constructors 
    public Contribution() {}

    public Contribution(User user, Employer employer,
                        BigDecimal employeeContribution,
                        BigDecimal employerContribution,
                        String contributionType) {
        this.user = user;
        this.employer = employer;
        this.employeeContribution = employeeContribution != null ? employeeContribution : BigDecimal.ZERO;
        this.employerContribution = employerContribution != null ? employerContribution : BigDecimal.ZERO;
        this.totalContribution = this.employeeContribution.add(this.employerContribution);
        this.contributionType = contributionType;
        this.contributedAt = new Date();
    }

    // Getters & Setters 
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Employer getEmployer() { return employer; }
    public void setEmployer(Employer employer) { this.employer = employer; }

    public BigDecimal getEmployeeContribution() { return employeeContribution; }
    public void setEmployeeContribution(BigDecimal employeeContribution) { 
        this.employeeContribution = employeeContribution; 
        recalcTotal();
    }

    public BigDecimal getEmployerContribution() { return employerContribution; }
    public void setEmployerContribution(BigDecimal employerContribution) { 
        this.employerContribution = employerContribution; 
        recalcTotal();
    }

    public BigDecimal getTotalContribution() { return totalContribution; }
    public void setTotalContribution(BigDecimal totalContribution) { this.totalContribution = totalContribution; }

    public String getContributionType() { return contributionType; }
    public void setContributionType(String contributionType) { this.contributionType = contributionType; }

    public Date getContributedAt() { return contributedAt; }
    public void setContributedAt(Date contributedAt) { this.contributedAt = contributedAt; }

    // Helper to always keep total up-to-date
    private void recalcTotal() {
        if (this.employeeContribution == null) this.employeeContribution = BigDecimal.ZERO;
        if (this.employerContribution == null) this.employerContribution = BigDecimal.ZERO;
        this.totalContribution = this.employeeContribution.add(this.employerContribution);
    }
}
