package com.financemanager.repository;

import com.financemanager.entity.RegexTemplate;
import com.financemanager.entity.TemplateStatus;
import com.financemanager.entity.TemplateType;
import com.financemanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for RegexTemplate entity operations.
 * Handles database queries for SMS parsing templates.
 */
@Repository
public interface RegexTemplateRepository extends JpaRepository<RegexTemplate, Long> {
    
    /**
     * Find all templates by status.
     * @param status The template status to filter by
     * @return List of templates with the specified status
     */
    List<RegexTemplate> findByStatus(TemplateStatus status);
    
    /**
     * Find all active templates for a specific sender address.
     * Used by parser engine to find matching templates for incoming SMS.
     * @param senderAddress The SMS sender address
     * @param status Template status (typically ACTIVE)
     * @return List of active templates for the sender
     */
    List<RegexTemplate> findBySenderAddressAndStatus(String senderAddress, TemplateStatus status);
    
    /**
     * Find all active templates for a specific sender address, ordered by usage count (most used first).
     * This prioritizes frequently used templates for better parsing performance.
     * @param senderAddress The SMS sender address
     * @param status Template status (typically ACTIVE)
     * @return List of active templates ordered by usage frequency descending
     */
    List<RegexTemplate> findBySenderAddressAndStatusOrderByUsageCountDesc(String senderAddress, TemplateStatus status);
    
    /**
     * Find templates created by a specific user.
     * @param user The user who created the templates
     * @return List of templates created by the user
     */
    List<RegexTemplate> findByCreatedBy(User user);
    
    /**
     * Find templates by bank name and type.
     * @param bankName The bank name
     * @param templateType The template type
     * @return List of matching templates
     */
    List<RegexTemplate> findByBankNameAndTemplateType(String bankName, TemplateType templateType);
    
    /**
     * Find all active templates ordered by creation date.
     * @return List of active templates
     */
    @Query("SELECT t FROM RegexTemplate t WHERE t.status = 'ACTIVE' ORDER BY t.createdAt DESC")
    List<RegexTemplate> findAllActiveTemplates();
    
    /**
     * Count templates by status for statistics.
     * @param status The template status
     * @return Count of templates
     */
    long countByStatus(TemplateStatus status);
    
    /**
     * Find active templates with the same sender and regex pattern.
     * Used to prevent duplicate templates from being activated.
     * @param senderAddress The SMS sender address
     * @param regexPattern The regex pattern
     * @param status Template status (typically ACTIVE)
     * @return List of matching templates
     */
    List<RegexTemplate> findBySenderAddressAndRegexPatternAndStatus(
        String senderAddress, 
        String regexPattern, 
        TemplateStatus status
    );
}
