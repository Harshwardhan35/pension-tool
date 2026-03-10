package com.pension.pension_Tool.dto;
public class EmployerDTO {

    private String id;               // Employer document ID
    private String name;             // Employer name
    private Double contributionRate; // Percentage of contribution (0–100)
    private String userId;           // User this employer is linked to

    public EmployerDTO() {}

    public EmployerDTO(String id, String name, Double contributionRate, String userId) {
        this.id = id;
        this.name = name;
        this.contributionRate = contributionRate;
        this.userId = userId;
    }

    // Getters and setters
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

    public Double getContributionRate() {
        return contributionRate;
    }
    public void setContributionRate(Double contributionRate) {
        this.contributionRate = contributionRate;
    }

    public String getUserId() {
        return userId;
    }
    public void setUserId(String userId) {
        this.userId = userId;
    }
}
