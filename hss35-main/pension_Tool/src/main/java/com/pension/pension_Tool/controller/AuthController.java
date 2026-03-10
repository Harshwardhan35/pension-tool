//AuthController handles user registration, login, email verification, profile access, profile updates, and contribution requests using JWT authentication.
package com.pension.pension_Tool.controller;
import com.pension.pension_Tool.dto.UserDTO;
import com.pension.pension_Tool.entity.ContributionRequest;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.AuthService;
import com.pension.pension_Tool.service.ContributionService;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.ContributionRequestRepository;
import com.pension.pension_Tool.service.VerificationTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
//import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ContributionService contributionService;

    @Autowired
    private ContributionRequestRepository contributionRequestRepository;

    @Autowired
    private VerificationTokenService verificationTokenService;

    //Register new user
    @PostMapping("/register")
    public ResponseEntity<String> registerUser(@RequestBody UserDTO userDTO) {
        //register now returns a message 
        String result = authService.register(userDTO);
        return ResponseEntity.ok(result);
    }

    //User login (with email verification check)
    @PostMapping("/login")
    public ResponseEntity<String> loginUser(@RequestBody UserDTO userDTO) {
        System.out.println("Attempting login for: " + userDTO.getEmail());

        //check if email is verified before issuing token
        Optional<User> userOpt = userRepository.findByEmail(userDTO.getEmail());
        if (userOpt.isPresent() && !userOpt.get().isEmailVerified()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body("Please verify your email before logging in.");
        }

        String token = authService.login(userDTO);

        if (token != null) {
            return ResponseEntity.ok(token);
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }
    }

    //Email verification endpoint
    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(@RequestParam("token") String token) {
        boolean isVerified = verificationTokenService.verifyToken(token);
        if (isVerified) {
            return ResponseEntity.ok("Email verified successfully. You can now log in.");
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid or expired verification token.");
        }
    }

     //Get logged-in user's profile
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        String email = jwtUtil.extractUsername(token);

        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        User user = optionalUser.get();
        return ResponseEntity.ok(new UserDTO(user));
    }

    //Update user profile details
   @PutMapping("/update")
    public ResponseEntity<String> updateUser(@RequestHeader("Authorization") String authHeader,
                                         @RequestBody UserDTO updatedData) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
    }

    String token = authHeader.substring(7);
    String email = jwtUtil.extractUsername(token);

    Optional<User> optionalUser = userRepository.findByEmail(email);
    if (optionalUser.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
    }

    User user = optionalUser.get();

    // keep salary history if changed
    if (user.getSalary() != updatedData.getSalary()) {
        User.SalaryEntry oldEntry = new User.SalaryEntry(user.getSalary(), new Date());
        user.getSalaryHistory().add(oldEntry);
    }

    // basic fields
    user.setFullName(updatedData.getFullName());
    user.setWorkStartDate(updatedData.getWorkStartDate());
    user.setRetirementDate(updatedData.getRetirementDate());
    user.setPensionSchemeType(updatedData.getPensionSchemeType());
    user.setSalary(updatedData.getSalary());
    user.setPersonalPensionRate(updatedData.getPersonalPensionRate());

    //persist employerId selection
    if ("Workplace Pension".equalsIgnoreCase(updatedData.getPensionSchemeType())) {
        user.setEmployerId(updatedData.getEmployerId());   //save it
    } else {
        user.setEmployerId(null);                          //clear if not workplace
    }

    userRepository.save(user);
    return ResponseEntity.ok("Profile updated successfully");
}


    //User submits a contribution request
    @PostMapping("/user/request-contribution")
    public ResponseEntity<String> requestContribution(@RequestHeader("Authorization") String authHeader,
                                                      @RequestBody Map<String, Object> request) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        String email = jwtUtil.extractUsername(token);

        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        //Get scheme type and amount
        String scheme = (String) request.get("schemeType");
        java.math.BigDecimal amount = java.math.BigDecimal.ZERO;

        if ("Personal Pension".equalsIgnoreCase(scheme)) {
            if (!request.containsKey("amount")) {
                return ResponseEntity.badRequest().body("Amount is required for Personal Pension.");
            }

            try {
                amount = new java.math.BigDecimal(request.get("amount").toString())
                        .setScale(2, java.math.RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("Invalid amount format.");
            }
        }

        String message = contributionService.requestContribution(email, scheme, amount);
        return ResponseEntity.ok(message);
    }

    //Get user's latest contribution request status
    @GetMapping("/user/contribution-status")
    public ResponseEntity<?> getLatestRequest(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        String email = jwtUtil.extractUsername(token);

        Optional<ContributionRequest> latestOpt = contributionRequestRepository
                .findFirstByUserEmailOrderByCreatedAtDesc(email);

        if (latestOpt.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        ContributionRequest latest = latestOpt.get();

        // Prepare response with request details
        Map<String, Object> response = Map.of(
                "schemeType", latest.getSchemeType(),
                "amount", latest.getAmount(),
                "status", latest.getStatus(),
                "deductedAmount", latest.getDeductedAmount(),
                "createdAt", latest.getCreatedAt()
        );

        return ResponseEntity.ok(response);
    }
}
