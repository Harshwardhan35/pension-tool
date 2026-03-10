//JwtUtil handles creation, validation, and decoding of JWT tokens used for user authentication.
package com.pension.pension_Tool.security.jwt;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    private static final String SECRET = "MySuperSecretKey1234567890!@#456789"; //Secret key for signing the token
    private static final long EXPIRATION_TIME = 1000 * 60 * 60 * 10; //10 hours

    private final Key key = Keys.hmacShaKeyFor(SECRET.getBytes()); //Generate HMAC SHA key from the secret

    //Extract user email (subject) from JWT token
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }

    public boolean validateToken(String token) {
        try {
            extractAllClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    //Generate a new JWT token using email as subject
    public String generateToken(String email) {
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, key) //Sign the token
                .compact();
    }

    //Internal method to parse and return all claims from the token
   private Claims extractAllClaims(String token) {
    return Jwts.parserBuilder()
            .setSigningKey(key)
            .build()                         
            .parseClaimsJws(token)
            .getBody();
}

}

