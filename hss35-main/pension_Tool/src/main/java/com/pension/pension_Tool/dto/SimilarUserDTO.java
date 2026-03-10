package com.pension.pension_Tool.dto;

public class SimilarUserDTO {

    private String fullName;
    private String email;
    private double salary;
    private Double personalPensionRate;
    private double similarityScore;

    public SimilarUserDTO() {
        // Default constructor
    }

    public SimilarUserDTO(String fullName, String email, double salary, Double personalPensionRate, double similarityScore) {
        this.fullName = fullName;
        this.email = email;
        this.salary = salary;
        this.personalPensionRate = personalPensionRate;
        this.similarityScore = similarityScore;
    }

    // Getters and Setters

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    public double getSimilarityScore() {
        return similarityScore;
    }

    public void setSimilarityScore(double similarityScore) {
        this.similarityScore = similarityScore;
    }
}
