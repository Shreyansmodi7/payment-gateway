package com.paymentgateway.repository;

import com.paymentgateway.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTransactionRef(String transactionRef);

    Page<Transaction> findByUserIdOrderByInitiatedAtDesc(Long userId, Pageable pageable);

    Page<Transaction> findByUserIdAndStatusOrderByInitiatedAtDesc(
            Long userId, Transaction.TransactionStatus status, Pageable pageable);

    Page<Transaction> findByUserIdAndTransactionTypeOrderByInitiatedAtDesc(
            Long userId, Transaction.TransactionType type, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.user.id = :userId " +
           "AND t.initiatedAt BETWEEN :from AND :to ORDER BY t.initiatedAt DESC")
    Page<Transaction> findByUserIdAndDateRange(
            @Param("userId") Long userId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.user.id = :userId AND t.status = 'COMPLETED' " +
           "AND t.transactionType = 'PAYMENT'")
    BigDecimal getTotalSpentByUser(@Param("userId") Long userId);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.user.id = :userId AND t.status = :status")
    long countByUserIdAndStatus(@Param("userId") Long userId,
                                @Param("status") Transaction.TransactionStatus status);

    List<Transaction> findByStatusAndInitiatedAtBefore(
            Transaction.TransactionStatus status, LocalDateTime cutoff);
}
