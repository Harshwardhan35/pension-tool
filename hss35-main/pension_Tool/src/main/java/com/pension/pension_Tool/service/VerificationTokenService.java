//VerificationTokenService defines the method to verify user email tokens during registration.
package com.pension.pension_Tool.service;

public interface VerificationTokenService {
     //Verifies the provided email verification token and activates the user account
    boolean verifyToken(String token);
}
