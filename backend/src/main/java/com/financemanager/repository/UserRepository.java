package com.financemanager.repository;

import com.financemanager.entity.User;
import com.financemanager.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User entity operations.
 * Provides database access methods for user management and authentication.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * Find user by username (used for login).
     * @param username The username to search for
     * @return Optional containing user if found
     */
    Optional<User> findByUsername(String username);
    
    /**
     * Find user by email.
     * @param email The email to search for
     * @return Optional containing user if found
     */
    Optional<User> findByEmail(String email);
    
    /**
     * Check if username already exists (for registration validation).
     * @param username The username to check
     * @return true if username exists
     */
    boolean existsByUsername(String username);
    
    /**
     * Check if email already exists (for registration validation).
     * @param email The email to check
     * @return true if email exists
     */
    boolean existsByEmail(String email);
    
    /**
     * Find all users by role (for admin features).
     * @param role The role to filter by
     * @return List of users with the specified role
     */
    List<User> findByRole(UserRole role);
}
