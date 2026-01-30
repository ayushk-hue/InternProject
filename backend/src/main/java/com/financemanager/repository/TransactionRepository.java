package com.financemanager.repository;

import com.financemanager.entity.Transaction;
import com.financemanager.entity.TransactionCategory;
import com.financemanager.entity.TransactionType;
import com.financemanager.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Repository interface for Transaction entity operations.
 * Provides queries for financial analytics and transaction management.
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    
    /**
     * Find all transactions for a user with pagination.
     * @param user The user
     * @param pageable Pagination parameters
     * @return Page of transactions
     */
    Page<Transaction> findByUser(User user, Pageable pageable);
    
    /**
     * Find transactions for a user within date range.
     * @param user The user
     * @param startDate Start date (inclusive)
     * @param endDate End date (inclusive)
     * @return List of transactions in the date range
     */
    @Query("SELECT t FROM Transaction t WHERE t.user = :user AND t.transactionDate BETWEEN :startDate AND :endDate ORDER BY t.transactionDate DESC")
    List<Transaction> findByUserAndDateRange(@Param("user") User user, 
                                              @Param("startDate") LocalDate startDate, 
                                              @Param("endDate") LocalDate endDate);
    
    /**
     * Find transactions by user and category.
     * @param user The user
     * @param category The category
     * @param pageable Pagination parameters
     * @return Page of transactions
     */
    Page<Transaction> findByUserAndCategory(User user, TransactionCategory category, Pageable pageable);
    
    /**
     * Find transactions by user and type.
     * @param user The user
     * @param transactionType The transaction type
     * @param pageable Pagination parameters
     * @return Page of transactions
     */
    Page<Transaction> findByUserAndTransactionType(User user, TransactionType transactionType, Pageable pageable);
    
    /**
     * Calculate total amount by type for a user in a date range.
     * @param user The user
     * @param transactionType The transaction type
     * @param startDate Start date
     * @param endDate End date
     * @return Total amount
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.user = :user AND t.transactionType = :type AND t.transactionDate BETWEEN :startDate AND :endDate")
    BigDecimal sumAmountByUserAndTypeAndDateRange(@Param("user") User user,
                                                    @Param("type") TransactionType transactionType,
                                                    @Param("startDate") LocalDate startDate,
                                                    @Param("endDate") LocalDate endDate);
    
    /**
     * Get category-wise spending breakdown for a user in a date range.
     * @param user The user
     * @param startDate Start date
     * @param endDate End date
     * @return List of [category, total_amount] arrays
     */
    @Query("SELECT t.category, SUM(t.amount) FROM Transaction t WHERE t.user = :user AND t.transactionDate BETWEEN :startDate AND :endDate GROUP BY t.category ORDER BY SUM(t.amount) DESC")
    List<Object[]> getCategoryWiseSpending(@Param("user") User user,
                                            @Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate);
    
    /**
     * Get latest transaction for a user (for current balance).
     * @param user The user
     * @return Latest transaction
     */
    @Query("SELECT t FROM Transaction t WHERE t.user = :user AND t.balance IS NOT NULL ORDER BY t.transactionDate DESC, t.createdAt DESC")
    List<Transaction> findLatestTransactionWithBalance(@Param("user") User user, Pageable pageable);
    
    /**
     * Count transactions by user.
     * @param user The user
     * @return Count of transactions
     */
    long countByUser(User user);
    
    /**
     * Find all transactions by user ordered by date descending.
     * @param user The user
     * @return List of transactions
     */
    List<Transaction> findByUserOrderByTransactionDateDesc(User user);
}
