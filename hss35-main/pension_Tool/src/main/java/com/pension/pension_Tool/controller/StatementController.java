// StatementController provides endpoints for users to view their pension statements and total contribution using JWT authentication.
package com.pension.pension_Tool.controller;
import com.pension.pension_Tool.entity.Statement;
// import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.StatementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/statements") 
public class StatementController {

    
    @Autowired
    private JwtUtil jwtUtil;

    // @Autowired
    // private UserRepository userRepository;

    @Autowired
    private StatementService statementService;

   //Get all pension statements for the logged-in user
    @GetMapping
    public ResponseEntity<?> getUserStatements(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7); //Remove "Bearer " prefix
        String email = jwtUtil.extractUsername(token);

    List<Statement> statements = statementService.getStatementsByUserEmail(email);
        return ResponseEntity.ok(statements); //Return list of statements
    }

    //Get total amount contributed by the logged-in user
@GetMapping("/contribution/total")
public ResponseEntity<Double> getTotalContribution(@RequestHeader("Authorization") String authHeader) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        return ResponseEntity.status(401).body(0.0);
    }

    String token = authHeader.substring(7);
    String email = jwtUtil.extractUsername(token);

    double total = statementService.getTotalContribution(email);
    return ResponseEntity.ok(total); //Return total contribution amount
}

}
