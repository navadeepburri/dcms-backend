package com.complaint.system.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    private static final String SECRET = "dcms-super-secret-key-2024-make-it-long-enough";
    private static final long EXPIRY = 1000 * 60 * 60 * 24;

    private Key getKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes());
    }

    public String generateToken(Long userId, String username, String role) {
        return Jwts.builder()
            .setSubject(username)
            .claim("userId", userId)
            .claim("role", role)
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + EXPIRY))
            .signWith(getKey(), SignatureAlgorithm.HS256)
            .compact();
    }

    public String extractUsername(String token) {
        return Jwts.parserBuilder().setSigningKey(getKey()).build()
            .parseClaimsJws(token).getBody().getSubject();
    }

    public String extractRole(String token) {
        return (String) Jwts.parserBuilder().setSigningKey(getKey()).build()
            .parseClaimsJws(token).getBody().get("role");
    }

    public Integer getUserIdFromToken(String token) {
        Object userId = Jwts.parserBuilder().setSigningKey(getKey()).build()
            .parseClaimsJws(token).getBody().get("userId");
        if (userId instanceof Integer) return (Integer) userId;
        if (userId instanceof Long)    return ((Long) userId).intValue();
        if (userId instanceof Number)  return ((Number) userId).intValue();
        return null;
    }

    public String getRoleFromToken(String token) {
        return extractRole(token);
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(getKey()).build().parseClaimsJws(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }
}