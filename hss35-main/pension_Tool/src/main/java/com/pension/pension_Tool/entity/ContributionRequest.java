//ContributionRequest represents a user's pension contribution request, including amount, scheme, status, and creation time.
package com.pension.pension_Tool.entity;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Document(collection = "contribution_requests") //MongoDB collection name
public class ContributionRequest {

    @Id
    private String id;
    private String userEmail;
    private String schemeType;
    private BigDecimal amount;         
    private BigDecimal deductedAmount; 

    private String status;
    private LocalDateTime createdAt;

    public ContributionRequest() {
        this.status = "Pending";
        this.createdAt = LocalDateTime.now();
    }

    public ContributionRequest(String userEmail, String schemeType, BigDecimal amount) {
        this.userEmail = userEmail;
        this.schemeType = schemeType;
        this.setAmount(amount);
        this.status = "Pending";
        this.createdAt = LocalDateTime.now();
    }

    //Getters and Setters 

    public String getId() {
        return id;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getSchemeType() {
        return schemeType;
    }

    public void setSchemeType(String schemeType) {
        this.schemeType = schemeType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    //Round deducted amount to 2 decimal places
    public void setAmount(BigDecimal amount) {
        if (amount != null) {
            this.amount = amount.setScale(2, RoundingMode.HALF_UP);
        } else {
            this.amount = null;
        }
    }

    public BigDecimal getDeductedAmount() {
        return deductedAmount;
    }

    public void setDeductedAmount(BigDecimal deductedAmount) {
        if (deductedAmount != null) {
            this.deductedAmount = deductedAmount.setScale(2, RoundingMode.HALF_UP);
        } else {
            this.deductedAmount = null;
        }
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
