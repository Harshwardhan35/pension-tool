package com.pension.pension_Tool.controller;

import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/user")
public class SalaryHistoryController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    //Get salary history and pension type
    @GetMapping("/salary-history")
    public ResponseEntity<?> getSalaryHistory(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.replace("Bearer ", "");
            String email = jwtUtil.extractUsername(token);

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(404).body("User not found");
            }

            User user = userOpt.get();

            Map<String, Object> response = new HashMap<>();
            response.put("fullName", user.getFullName());
            response.put("pensionSchemeType", user.getPensionSchemeType());
            response.put("currentSalary", user.getSalary());
            response.put("salaryHistory", user.getSalaryHistory());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(401).body("Invalid or missing token");
        }
    }

    //update salary and log previous salary into salaryHistory
    @PostMapping("/update-salary")
    public ResponseEntity<?> updateSalary(@RequestHeader("Authorization") String authHeader,
                                          @RequestBody Map<String, Object> payload) {
        try {
            String token = authHeader.replace("Bearer ", "");
            String email = jwtUtil.extractUsername(token);

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(404).body("User not found");
            }

            if (!payload.containsKey("amount")) {
                return ResponseEntity.badRequest().body("Missing 'amount' field in request body");
            }

            double newSalary = Double.parseDouble(payload.get("amount").toString());
            User user = userOpt.get();

            //Only log if salary actually changed
            if (user.getSalary() != newSalary) {
                User.SalaryEntry oldEntry = new User.SalaryEntry(user.getSalary(), new Date());
                user.getSalaryHistory().add(oldEntry);
                user.setSalary(newSalary);
                userRepository.save(user);
                return ResponseEntity.ok("Salary updated and history recorded.");
            } else {
                return ResponseEntity.ok("No change: new salary is the same as current.");
            }

        } catch (Exception e) {
            return ResponseEntity.status(400).body("Error updating salary: " + e.getMessage());
        }
    }
}
