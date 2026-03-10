/*
 * UserSimilarityController.java
 *  
 * Exposes a protected GET endpoint:  /api/user/similar?k=5
 * 1) Reads the JWT from the "Authorization: Bearer <token>" header.
 * 2) Extracts the current user's email from the token (via JwtUtil).
 * 3) Loads the current user from MongoDB (UserRepository).
 * 4) Delegates to UserSimilarityService to compute the top-k similar users.
 * 5) Returns that list as JSON to the frontend (similarUsers.js).
 *
 * End-to-end flow:
 * similarUsers.js  =  GET /api/user/similar?k=5
 *   SecurityConfig + JwtAuthFilter (validates token using JwtUtil)
 *   UserSimilarityController#getSimilarUsers(...)
 *   UserSimilarityService#findNearestUsers(currentUser, k)
 *   UserRepository / ContributionRequestRepository (DB lookups)
 *   JSON list back to similarUsers.js (rendered in the table)
 */

package com.pension.pension_Tool.controller;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.service.UserSimilarityService;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserSimilarityController {

    @Autowired
    private UserSimilarityService similarityService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * Endpoint: Get similar users using KNN matching
     * Example: GET /api/user/similar?k=5
     */
    @GetMapping("/similar")
    public List<User> getSimilarUsers(
            @RequestParam(defaultValue = "5") int k,
            HttpServletRequest request) {

        // Extract JWT token from Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header");
        }
        String token = authHeader.substring(7);

        // Extract email from token
        String email = jwtUtil.extractUsername(token);
        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Get top-k similar users
        return similarityService.findNearestUsers(currentUser, k);
    }
}
