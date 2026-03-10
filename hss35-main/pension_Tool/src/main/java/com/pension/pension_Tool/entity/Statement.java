// Statement represents a record of a pension-related transaction (e.g., deduction or contribution) for a user.
package com.pension.pension_Tool.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;                
import org.springframework.data.mongodb.core.index.CompoundIndex;       
import org.springframework.data.mongodb.core.index.CompoundIndexes;     
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Document(collection = "statements") // MongoDB collection for storing user statements
@CompoundIndexes({                                                       
    @CompoundIndex(
        name = "user_msg_amt_ts",
        def  = "{ 'userEmail': 1, 'message': 1, 'amount': 1, 'timestamp': 1 }"
    )
})
public class Statement {

    @Id
    private String id;

    @Indexed                                                     
    private String userEmail;

    private String message;

    // if you want perfect monetary precision, switch to BigDecimal end-to-end.
    private double amount;

    @Indexed                                                     
    private Date timestamp;

    // Constructors
    public Statement() {}                                        

    //convenience ctor
    public Statement(String userEmail, String message, double amount, Date timestamp) {
        this.userEmail = userEmail;
        this.message = message;
        this.amount = amount;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }

    public String getUserEmail() {
        return userEmail;
    }
    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getMessage() {
        return message;
    }
    public void setMessage(String message) {
        this.message = message;
    }

    public double getAmount() {
        return amount;
    }
    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Date getTimestamp() {
        return timestamp;
    }
    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }
}
