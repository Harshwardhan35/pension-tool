//EmailService defines the method for sending email verification links to users.
package com.pension.pension_Tool.service;

public interface EmailService {
    void sendVerificationEmail(String toEmail, String token);
}
