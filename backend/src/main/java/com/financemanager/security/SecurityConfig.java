package com.financemanager.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security configuration for JWT-based authentication.
 * 
 * Key security decisions:
 * 1. CSRF disabled: Not needed for stateless JWT authentication (no cookies)
 * 2. Session management: STATELESS - no server-side sessions
 * 3. BCrypt password encoder: Industry standard with configurable strength
 * 4. Role-based access control: Separate endpoints for MAKER and CHECKER
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    
    @Autowired
    private CustomUserDetailsService userDetailsService;
    
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;
    
    /**
     * Configure HTTP security with JWT authentication.
     * @param http HttpSecurity object
     * @return SecurityFilterChain
     * @throws Exception if configuration error occurs
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Disable CSRF completely (not needed for JWT stateless authentication)
                .csrf(csrf -> csrf.disable())
                
                // Disable frame options for H2 console
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin()))
                
                // Enable CORS for React frontend
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                
                // Configure authorization rules
                .authorizeHttpRequests(auth -> auth
                        // H2 Console (development only)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")).permitAll()
                        
                        // Public endpoints (no authentication required)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/auth/**")).permitAll()
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/api/auth/**")).permitAll()
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/error")).permitAll()
                        
                        // Shared endpoint - field names reference (both MAKER and CHECKER need this)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/maker/field-names")).hasAnyRole("MAKER", "CHECKER")
                        
                        // Maker endpoints (MAKER role required)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/maker/**")).hasRole("MAKER")
                        
                        // Checker endpoints (CHECKER role required)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/checker/**")).hasRole("CHECKER")
                        
                        // User endpoints (USER role required)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/user/**")).hasRole("USER")
                        
                        // Transaction endpoints (all authenticated users can access)
                        .requestMatchers(AntPathRequestMatcher.antMatcher("/transactions/**")).hasAnyRole("MAKER", "CHECKER", "USER")
                        
                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )
                
                // Set session management to stateless (no sessions)
                // Each request must contain JWT token
                .sessionManagement(session -> 
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                
                // Add custom authentication provider
                .authenticationProvider(authenticationProvider())
                
                // Add JWT filter before username/password authentication filter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
    
    /**
     * Configure CORS to allow React frontend to communicate with backend.
     * @return CorsConfigurationSource
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:5173", "http://localhost:3000",
                "http://127.0.0.1:5173", "http://127.0.0.1:3000"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
    
    /**
     * Password encoder bean.
     * Uses BCrypt with strength 12 (2^12 = 4096 rounds).
     * Why BCrypt? 
     * - Slow by design (prevents brute force attacks)
     * - Includes salt automatically (prevents rainbow table attacks)
     * - Adaptive: can increase rounds as computing power increases
     * @return PasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
    
    /**
     * Authentication provider bean.
     * Connects our custom UserDetailsService with password encoder.
     * @return DaoAuthenticationProvider
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }
    
    /**
     * Authentication manager bean.
     * Required for authenticating users during login.
     * @param config Authentication configuration
     * @return AuthenticationManager
     * @throws Exception if configuration error occurs
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
