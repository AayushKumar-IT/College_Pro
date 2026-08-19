package com.studguard.controller;

import com.studguard.model.AuthToken;
import com.studguard.model.User;
import com.studguard.repository.AuthTokenRepository;
import com.studguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {
    
    private final AuthTokenRepository authTokenRepository;
    private final UserRepository userRepository;
    
    @PostMapping("/tokens")
    public ResponseEntity<?> generateToken(@RequestBody Map<String, String> request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User superAdmin = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        String purposeStr = request.get("purpose");
        Long expiryHours = request.containsKey("expiryHours") ? 
            Long.parseLong(request.get("expiryHours")) : 24;
        
        AuthToken.Purpose purpose;
        try {
            purpose = AuthToken.Purpose.valueOf(purposeStr);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid purpose. Must be: ADMIN_ACCESS, FACULTY_ACCESS, ACCOUNT_ACTIVATION"
            ));
        }
        
        // Generate unique token
        String tokenValue;
        do {
            tokenValue = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        } while (authTokenRepository.existsByTokenAndStatus(tokenValue, AuthToken.Status.ACTIVE));
        
        AuthToken authToken = new AuthToken();
        authToken.setToken(tokenValue);
        authToken.setPurpose(purpose);
        authToken.setCreatedBy(superAdmin.getId());
        authToken.setExpiresAt(LocalDateTime.now().plusHours(expiryHours));
        authToken.setStatus(AuthToken.Status.ACTIVE);
        
        authTokenRepository.save(authToken);
        
        Map<String, Object> response = new HashMap<>();
        response.put("token", tokenValue);
        response.put("purpose", purpose);
        response.put("expiresAt", authToken.getExpiresAt());
        response.put("createdAt", authToken.getCreatedAt());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/tokens")
    public ResponseEntity<?> getTokens() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User superAdmin = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        List<AuthToken> tokens = authTokenRepository.findByCreatedBy(superAdmin.getId());
        
        // Clean expired tokens
        List<AuthToken> expiredTokens = authTokenRepository.findByStatusAndExpiresAtBefore(
            AuthToken.Status.ACTIVE, LocalDateTime.now()
        );
        for (AuthToken token : expiredTokens) {
            token.setStatus(AuthToken.Status.EXPIRED);
            authTokenRepository.save(token);
        }
        
        return ResponseEntity.ok(tokens);
    }
    
    @DeleteMapping("/tokens/{id}")
    public ResponseEntity<?> revokeToken(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User superAdmin = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        AuthToken token = authTokenRepository.findById(id).orElse(null);
        if (token == null) {
            return ResponseEntity.notFound().build();
        }
        
        if (!token.getCreatedBy().equals(superAdmin.getId())) {
            return ResponseEntity.status(403).body("You can only revoke tokens you created");
        }
        
        token.setStatus(AuthToken.Status.REVOKED);
        token.setRevokedAt(LocalDateTime.now());
        token.setRevokedBy(superAdmin.getId());
        authTokenRepository.save(token);
        
        return ResponseEntity.ok(Map.of(
            "message", "Token revoked successfully",
            "tokenId", id
        ));
    }
    
    @GetMapping("/tokens/{id}/status")
    public ResponseEntity<?> getTokenStatus(@PathVariable Long id) {
        AuthToken token = authTokenRepository.findById(id).orElse(null);
        if (token == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(Map.of(
            "id", token.getId(),
            "status", token.getStatus(),
            "expiresAt", token.getExpiresAt(),
            "usedAt", token.getUsedAt(),
            "revokedAt", token.getRevokedAt()
        ));
    }
}