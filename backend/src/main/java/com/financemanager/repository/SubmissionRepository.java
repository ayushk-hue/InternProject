package com.financemanager.repository;

import com.financemanager.entity.Submission;
import com.financemanager.entity.SubmissionStatus;
import com.financemanager.entity.SubmissionType;
import com.financemanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for Submission entity operations.
 * Handles database queries for the maker-checker approval queue.
 */
@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    
    /**
     * Find all submissions by status.
     * @param status The submission status
     * @return List of submissions with the specified status
     */
    List<Submission> findByStatus(SubmissionStatus status);
    
    /**
     * Find all pending submissions ordered by submission time (FIFO).
     * Used by checker to see approval queue.
     * @param status The submission status (PENDING)
     * @return List of pending submissions
     */
    List<Submission> findByStatusOrderBySubmittedAtAsc(SubmissionStatus status);
    
    /**
     * Find submissions by maker.
     * @param user The maker who submitted
     * @return List of submissions by the user
     */
    List<Submission> findBySubmittedBy(User user);
    
    /**
     * Find submissions reviewed by a specific checker.
     * @param user The checker who reviewed
     * @return List of submissions reviewed by the user
     */
    List<Submission> findByReviewedBy(User user);
    
    /**
     * Find submissions by type and status.
     * @param submissionType The submission type
     * @param status The submission status
     * @return List of matching submissions
     */
    List<Submission> findBySubmissionTypeAndStatus(SubmissionType submissionType, SubmissionStatus status);
    
    /**
     * Count pending submissions for statistics.
     * @return Count of pending submissions
     */
    @Query("SELECT COUNT(s) FROM Submission s WHERE s.status = 'PENDING'")
    long countPendingSubmissions();
    
    /**
     * Find submissions by maker and status ordered by submission time.
     * @param user The maker
     * @param status The status
     * @return List of submissions
     */
    List<Submission> findBySubmittedByAndStatusOrderBySubmittedAtDesc(User user, SubmissionStatus status);
}
