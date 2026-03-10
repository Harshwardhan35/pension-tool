//VerificationTokenServiceImpl verifies email tokens, updates user status, and handles token expiration cleanup.
package com.pension.pension_Tool.service.impl;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.entity.VerificationToken;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.VerificationTokenRepository;
import com.pension.pension_Tool.service.VerificationTokenService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class VerificationTokenServiceImpl implements VerificationTokenService {

    @Autowired
    private VerificationTokenRepository tokenRepository;

    @Autowired
    private UserRepository userRepository;

    //Verifies the token, marks email as verified, and deletes token if valid
    @Override
    public boolean verifyToken(String token) {
        Optional<VerificationToken> optionalToken = tokenRepository.findByToken(token);

        //If token doesn't exist → invalid link
        if (optionalToken.isEmpty()) {
            return false;
        }

        VerificationToken verificationToken = optionalToken.get();

        //If token is expired, delete and return false
        if (verificationToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            tokenRepository.delete(verificationToken); // cleanup expired
            return false;
        }
        
        //Mark user as verified
        User user = verificationToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        tokenRepository.delete(verificationToken);  //Remove the token after successful verification
        return true;
    }
}
