// AdminController manages user data, pension deductions, and contribution request approvals/rejections for admin operations.
package com.pension.pension_Tool.controller;

import com.pension.pension_Tool.entity.ContributionRequest;
import com.pension.pension_Tool.entity.Employer;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.ContributionRequestRepository;
import com.pension.pension_Tool.repository.EmployerRepository;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.service.StatementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StatementService statementService;

    @Autowired
    private ContributionRequestRepository contributionRequestRepository;

    @Autowired
    private EmployerRepository employerRepository;

    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }
    @GetMapping("/employer-rate/{email}")
    public ResponseEntity<Double> getEmployerRate(@PathVariable String email) {
        Optional<User> opt = userRepository.findByEmail(email);
        if (opt.isEmpty()) return ResponseEntity.badRequest().body(0.0);

        User user = opt.get();
        if (!"Workplace Pension".equalsIgnoreCase(user.getPensionSchemeType())
                || user.getEmployerId() == null || user.getEmployerId().isBlank()) {
            return ResponseEntity.ok(0.0);
        }

        return employerRepository.findById(user.getEmployerId())
                .filter(Employer::isActive)
                .map(emp -> ResponseEntity.ok(emp.getEmployerRatePercent()))
                .orElse(ResponseEntity.ok(0.0));
    }

    @PutMapping("/deduct/{email}")
    public ResponseEntity<String> deductPension(@PathVariable String email,
                                                @RequestParam BigDecimal amount) {
        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) return ResponseEntity.badRequest().body("User not found");

        User user = optionalUser.get();
        BigDecimal annualSalary = BigDecimal.valueOf(user.getSalary());

        if (annualSalary.compareTo(amount) < 0) {
            return ResponseEntity.badRequest().body("Insufficient salary");
        }

        // Employee deduction (rounded to 2dp)
        BigDecimal employeeAmount = amount.setScale(2, RoundingMode.HALF_UP);

        // Employer contribution (Workplace Pension only, if active employer linked)
        BigDecimal employerAmount = BigDecimal.ZERO;
        if ("Workplace Pension".equalsIgnoreCase(user.getPensionSchemeType())
                && user.getEmployerId() != null && !user.getEmployerId().isBlank()) {

            Employer employer = employerRepository.findById(user.getEmployerId()).orElse(null);
            if (employer != null && employer.isActive()) {
                BigDecimal monthlySalary = annualSalary.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
                BigDecimal employerRate = BigDecimal.valueOf(employer.getEmployerRatePercent())
                        .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
                employerAmount = monthlySalary.multiply(employerRate).setScale(2, RoundingMode.HALF_UP);
            }
        }

        // Update user's annual salary after the employee deduction
        BigDecimal updatedAnnual = annualSalary.subtract(employeeAmount).setScale(2, RoundingMode.HALF_UP);
        user.setSalary(updatedAnnual.doubleValue());
        userRepository.save(user);

        // Record statements (exactly two max)
        statementService.saveStatement(email, "Pension deducted by admin (employee)", employeeAmount.doubleValue());
        if (employerAmount.compareTo(BigDecimal.ZERO) > 0) {
            statementService.saveStatement(email, "Employer contribution (match)", employerAmount.doubleValue());
        }

        // Update most recent approved request's employee deducted amount (for reference)
        ContributionRequest latest = contributionRequestRepository
                .findTopByUserEmailAndStatusOrderByCreatedAtDesc(email, "Approved");
        if (latest != null) {
            latest.setDeductedAmount(employeeAmount);
            contributionRequestRepository.save(latest);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Pension of £").append(employeeAmount).append(" deducted from ").append(email);
        if (employerAmount.compareTo(BigDecimal.ZERO) > 0) {
            sb.append("; employer added £").append(employerAmount);
        }
        return ResponseEntity.ok(sb.toString());
    }


    @GetMapping("/contribution-requests")
    public ResponseEntity<List<ContributionRequest>> getPendingRequests() {
        return ResponseEntity.ok(contributionRequestRepository.findByStatus("Pending"));
    }


    @PostMapping("/contribution-approve")
    public ResponseEntity<String> approveRequest(@RequestBody java.util.Map<String, String> payload) {
        String id = payload.get("id");
        Optional<ContributionRequest> optional = contributionRequestRepository.findById(id);
        if (optional.isEmpty()) return ResponseEntity.badRequest().body("Request not found");

        ContributionRequest req = optional.get();

        Optional<User> userOpt = userRepository.findByEmail(req.getUserEmail());
        if (userOpt.isEmpty()) return ResponseEntity.badRequest().body("User not found");

        User user = userOpt.get();
        BigDecimal annualSalary = BigDecimal.valueOf(user.getSalary());
        BigDecimal monthlySalary = annualSalary.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        // Employee percent: use request amount if > 0, otherwise (for Workplace Pension) default to 3% (old logic)
        BigDecimal percent;
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            percent = "Workplace Pension".equalsIgnoreCase(user.getPensionSchemeType())
                    ? BigDecimal.valueOf(3)   // default to 3% for Workplace Pension
                    : BigDecimal.ZERO;        // otherwise keep 0
        } else {
            percent = req.getAmount();
        }

        BigDecimal employeeDeductedAmount = monthlySalary
                .multiply(percent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);

        // Employer preview amount (not stored here)
        BigDecimal employerAmount = BigDecimal.ZERO;
        if ("Workplace Pension".equalsIgnoreCase(user.getPensionSchemeType())
                && user.getEmployerId() != null && !user.getEmployerId().isBlank()) {
            Employer employer = employerRepository.findById(user.getEmployerId()).orElse(null);
            if (employer != null && employer.isActive()) {
                BigDecimal employerRate = BigDecimal.valueOf(employer.getEmployerRatePercent())
                        .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
                employerAmount = monthlySalary.multiply(employerRate).setScale(2, RoundingMode.HALF_UP);
            }
        }

        // Save approval only
        req.setStatus("Approved");
        req.setDeductedAmount(employeeDeductedAmount);
        contributionRequestRepository.save(req);

        String msg = "Request approved for " + req.getUserEmail()
                + " (employee £" + employeeDeductedAmount
                + (employerAmount.compareTo(BigDecimal.ZERO) > 0 ? ", employer £" + employerAmount : "")
                + ")";
        return ResponseEntity.ok(msg);
    }

    @PostMapping("/contribution-reject")
    public ResponseEntity<String> rejectRequest(@RequestBody java.util.Map<String, String> payload) {
        String id = payload.get("id");
        Optional<ContributionRequest> optional = contributionRequestRepository.findById(id);
        if (optional.isEmpty()) return ResponseEntity.badRequest().body("Request not found");

        ContributionRequest req = optional.get();
        req.setStatus("Rejected");
        contributionRequestRepository.save(req);

        return ResponseEntity.ok("Request rejected for " + req.getUserEmail());
    }

    // Latest approved request for a user (used by admin Cut flow)
    @GetMapping("/contribution-request/{email}")
    public ResponseEntity<ContributionRequest> getLatestApprovedRequestByEmail(@PathVariable String email) {
        ContributionRequest latest = contributionRequestRepository
                .findTopByUserEmailAndStatusOrderByCreatedAtDesc(email, "Approved");
        if (latest == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(latest);
    }
}
