package com.financemanager.controller;

import com.financemanager.dto.AuthResponse;
import com.financemanager.dto.LoginRequest;
import com.financemanager.dto.MessageResponse;
import com.financemanager.dto.RegisterRequest;
import com.financemanager.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for authentication endpoints.
 * Handles user registration and login.
 * 
 * These endpoints are public (no authentication required) as configured in SecurityConfig.
 */
@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class AuthController {
    
    @Autowired
    private AuthService authService;
    
    /**
     * Register a new user.
     * 
     * Endpoint: POST /api/auth/register
     * Access: Public (no authentication required)
     * 
     * Request body:
     * {
     *   "username": "john_maker",
     *   "email": "john@example.com",
     *   "password": "StrongPass123!",
     *   "role": "MAKER"
     * }
     * 
     * Response: 201 Created
     * {
     *   "message": "User registered successfully"
     * }
     * 
     * @param request Registration request
     * @return Success message
     */
    @PostMapping("/register")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        String message = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new MessageResponse(message));
    }
    
    /**
     * Login user and generate JWT token.
     * 
     * Endpoint: POST /api/auth/login
     * Access: Public (no authentication required)
     * 
     * Request body:
     * {
     *   "username": "john_maker",
     *   "password": "StrongPass123!"
     * }
     * 
     * Response: 200 OK
     * {
     *   "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
     *   "username": "john_maker",
     *   "role": "MAKER",
     *   "expiresIn": 86400000
     * }
     * 
     * Frontend should:
     * 1. Store token in localStorage
     * 2. Include token in Authorization header: "Bearer <token>"
     * 3. Redirect to appropriate dashboard based on role
     * 
     * @param request Login request
     * @return Authentication response with JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * Health check endpoint.
     * @return Simple message
     */
    @GetMapping("/health")
    public ResponseEntity<MessageResponse> health() {
        return ResponseEntity.ok(new MessageResponse("Auth service is running"));
    }
}
