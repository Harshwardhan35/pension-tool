// AuthServiceImpl implements user registration, login (with JWT), profile update, and email verification logic.
package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.dto.UserDTO;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.entity.VerificationToken;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.VerificationTokenRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.AuthService;
import com.pension.pension_Tool.service.EmailService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private VerificationTokenRepository tokenRepository;

    // Handles user registration and sends verification email
    @Override
    public String register(UserDTO dto) {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        // Create new user with encoded password
        User user = new User();
        user.setFullName(dto.getFullName());
        user.setWorkStartDate(dto.getWorkStartDate());
        user.setRetirementDate(dto.getRetirementDate());
        user.setEmail(dto.getEmail());
        user.setPensionSchemeType(dto.getPensionSchemeType());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setSalary(dto.getSalary());
        user.setPersonalPensionRate(dto.getPersonalPensionRate());
        user.setEmailVerified(false);  // Unverified by default

        //Persist chosen employer for Workplace Pension, else null
        if ("Workplace Pension".equalsIgnoreCase(dto.getPensionSchemeType())) {
            user.setEmployerId(dto.getEmployerId());     
        } else {
            user.setEmployerId(null);              
        }

        userRepository.save(user);

        // Generate verification token
        String token = UUID.randomUUID().toString();
        VerificationToken verificationToken = new VerificationToken(
            token,
            user,
            LocalDateTime.now().plusMinutes(30) // token expires in 30 minutes
        );
        tokenRepository.save(verificationToken);

        // Debugging log
        System.out.println("✅ Generated token for " + user.getEmail() + ": " + token);

        // Try-catch around email send for debugging
        try {
            emailService.sendVerificationEmail(user.getEmail(), token);
            System.out.println("✅ Verification email triggered to " + user.getEmail());
        } catch (Exception e) {
            System.err.println("❌ Failed to send verification email to " + user.getEmail());
            e.printStackTrace();
            return "Registration failed: Unable to send verification email.";
        }

        return "Registration successful! Please check your email to verify your account.";
    }

    // Authenticates user and returns JWT token
    @Override
    public String login(UserDTO userDTO) {
        Optional<User> userOpt = userRepository.findByEmail(userDTO.getEmail());
        if (userOpt.isEmpty()) {
            System.out.println("❌ No user found with email: " + userDTO.getEmail());
            return null;
        }

        // Check if password matches the encoded one
        User user = userOpt.get();
        boolean matches = passwordEncoder.matches(userDTO.getPassword(), user.getPassword());

        if (!matches) {
            System.out.println("❌ Password mismatch for user: " + userDTO.getEmail());
            return null;
        }

        // Allow login only if email is verified (skip check for ADMIN)
        if (!user.isEmailVerified() && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            System.out.println("⛔ Email not verified: " + user.getEmail());
            return null;
        }

        System.out.println("✅ Login success for: " + user.getEmail());
        return jwtUtil.generateToken(user.getEmail());
    }

    // Updates profile data for the given user
    @Override
    public String updateProfile(String email, UserDTO dto) {
        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return "User not found";
        }

        User user = optionalUser.get();
        user.setFullName(dto.getFullName());
        user.setWorkStartDate(dto.getWorkStartDate());
        user.setRetirementDate(dto.getRetirementDate());
        user.setPensionSchemeType(dto.getPensionSchemeType());
        user.setSalary(dto.getSalary());
        user.setPersonalPensionRate(dto.getPersonalPensionRate());

        //Keep employer mapping consistent when profile is updated
        if ("Workplace Pension".equalsIgnoreCase(dto.getPensionSchemeType())) {
            user.setEmployerId(dto.getEmployerId());     
        } else {
            user.setEmployerId(null);                    
        }

        userRepository.save(user); // Save updated profile
        return "Profile updated successfully";
    }
}
