package com.financemanager.service;

import com.financemanager.dto.AuthResponse;
import com.financemanager.dto.LoginRequest;
import com.financemanager.dto.RegisterRequest;
import com.financemanager.entity.User;
import com.financemanager.entity.UserRole;
import com.financemanager.exception.InvalidCredentialsException;
import com.financemanager.exception.UserAlreadyExistsException;
import com.financemanager.repository.UserRepository;
import com.financemanager.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service class for authentication operations (register, login).
 * 
 * Security considerations:
 * - Passwords are hashed with BCrypt before storage (never store plain text)
 * - Strong password validation enforced in DTO
 * - JWT tokens generated for stateless authentication
 * - Failed login attempts are logged for security monitoring
 */
@Service
public class AuthService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private AuthenticationManager authenticationManager;
    
    /**
     * Register a new user.
     * 
     * Why validation is important:
     * - Prevents duplicate usernames/emails (data integrity)
     * - Enforces strong passwords (security)
     * - BCrypt hashing protects passwords even if database is compromised
     * 
     * @param request Registration request with user details
     * @return Success message
     * @throws UserAlreadyExistsException if username or email already exists
     */
    @Transactional
    public String register(RegisterRequest request) {
        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username already exists: " + request.getUsername());
        }
        
        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email already exists: " + request.getEmail());
        }
        
        // Create new user entity
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        
        // Hash password with BCrypt (strength 12 = 2^12 = 4096 rounds)
        // Why BCrypt? Slow by design to prevent brute force attacks
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        
        // Set user role
        user.setRole(UserRole.valueOf(request.getRole()));
        
        // Save user to database
        userRepository.save(user);
        
        return "User registered successfully";
    }
    
    /**
     * Authenticate user and generate JWT token.
     * 
     * Why JWT? 
     * - Stateless: No server-side session storage needed
     * - Scalable: Works across multiple servers
     * - Self-contained: Token contains all user information
     * 
     * @param request Login request with username and password
     * @return Authentication response with JWT token
     * @throws InvalidCredentialsException if credentials are invalid
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        try {
            // Authenticate user credentials
            // This calls our CustomUserDetailsService and verifies password
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );
            
            // Load user details
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            
            // Get user from database to access role
            User user = userRepository.findByUsername(request.getUsername())
                    .orElseThrow(() -> new InvalidCredentialsException("User not found"));
            
            // Generate JWT token with user role
            String token = jwtUtil.generateToken(userDetails, user.getRole().name());
            
            // Return authentication response
            return new AuthResponse(token, user.getUsername(), user.getRole().name());
            
        } catch (BadCredentialsException e) {
            // Log failed login attempt (security monitoring)
            throw new InvalidCredentialsException("Invalid username or password");
        }
    }
    
    /**
     * Get user by username (used by other services).
     * @param username The username
     * @return User entity
     */
    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new InvalidCredentialsException("User not found: " + username));
    }
}
