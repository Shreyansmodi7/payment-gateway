package com.paymentgateway.controller;

import com.paymentgateway.dto.ApiResponse;
import com.paymentgateway.dto.PaymentDto;
import com.paymentgateway.model.Transaction;
import com.paymentgateway.model.User;
import com.paymentgateway.repository.TransactionRepository;
import com.paymentgateway.repository.UserRepository;
import com.paymentgateway.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin", description = "Admin-only endpoints for monitoring and management")
public class AdminController {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final PaymentService paymentService;

    @GetMapping("/dashboard")
    @Operation(summary = "Platform-level metrics overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalUsers", userRepository.count());
        metrics.put("totalTransactions", transactionRepository.count());

        long completed = transactionRepository.findAll().stream()
                .filter(t -> t.getStatus() == Transaction.TransactionStatus.COMPLETED).count();
        long failed = transactionRepository.findAll().stream()
                .filter(t -> t.getStatus() == Transaction.TransactionStatus.FAILED).count();

        metrics.put("completedTransactions", completed);
        metrics.put("failedTransactions", failed);
        metrics.put("successRate", transactionRepository.count() > 0
                ? String.format("%.1f%%", (completed * 100.0) / transactionRepository.count())
                : "N/A");

        BigDecimal totalVolume = transactionRepository.findAll().stream()
                .filter(t -> t.getStatus() == Transaction.TransactionStatus.COMPLETED
                        && t.getTransactionType() == Transaction.TransactionType.PAYMENT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        metrics.put("totalPaymentVolume", totalVolume);

        return ResponseEntity.ok(ApiResponse.success(metrics, "Dashboard metrics"));
    }

    @GetMapping("/users")
    @Operation(summary = "List all users with pagination")
    public ResponseEntity<ApiResponse<Page<User>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                userRepository.findAll(PageRequest.of(page, size))));
    }

    @GetMapping("/users/{userId}/transactions")
    @Operation(summary = "Get all transactions for a specific user")
    public ResponseEntity<ApiResponse<Page<PaymentDto.TransactionSummary>>> getUserTransactions(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<PaymentDto.TransactionSummary> txns = transactionRepository
                .findByUserIdOrderByInitiatedAtDesc(userId, PageRequest.of(page, size))
                .map(paymentService::toTransactionSummary);
        return ResponseEntity.ok(ApiResponse.success(txns));
    }

    @PatchMapping("/users/{userId}/toggle-active")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<ApiResponse<String>> toggleUserActive(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> com.paymentgateway.exception.PaymentGatewayException.notFound("User not found"));
        user.setActive(!user.isActive());
        userRepository.save(user);
        String state = user.isActive() ? "activated" : "deactivated";
        return ResponseEntity.ok(ApiResponse.success(null, "User account " + state));
    }
}
