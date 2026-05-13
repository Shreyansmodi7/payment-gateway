package com.paymentgateway.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDto {

    // ── Payment Request ───────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PaymentRequest {

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        @DecimalMax(value = "1000000.00", message = "Amount must not exceed 1,000,000")
        @Digits(integer = 13, fraction = 2, message = "Invalid amount format")
        private BigDecimal amount;

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        private String currency;

        @NotNull(message = "Payment method ID is required")
        private Long paymentMethodId;

        @NotBlank(message = "Description is required")
        @Size(max = 255, message = "Description must not exceed 255 characters")
        private String description;

        @Size(max = 100, message = "Merchant name must not exceed 100 characters")
        private String merchantName;

        @Size(max = 50, message = "Merchant reference must not exceed 50 characters")
        private String merchantRef;
    }

    // ── Refund Request ────────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RefundRequest {

        @NotBlank(message = "Transaction reference is required")
        private String transactionRef;

        @DecimalMin(value = "0.01", message = "Refund amount must be at least 0.01")
        private BigDecimal amount;   // null = full refund

        @Size(max = 255)
        private String reason;
    }

    // ── Payment Response ──────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PaymentResponse {
        private String transactionRef;
        private String status;
        private BigDecimal amount;
        private String currency;
        private BigDecimal feeAmount;
        private BigDecimal netAmount;
        private String description;
        private String merchantName;
        private String gatewayRef;
        private LocalDateTime initiatedAt;
        private LocalDateTime completedAt;
        private String message;
    }

    // ── Transaction Summary ───────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TransactionSummary {
        private Long id;
        private String transactionRef;
        private BigDecimal amount;
        private String currency;
        private BigDecimal feeAmount;
        private BigDecimal netAmount;
        private String status;
        private String transactionType;
        private String description;
        private String merchantName;
        private String paymentMethod;
        private LocalDateTime initiatedAt;
        private LocalDateTime completedAt;
    }

    // ── Top-Up Request ────────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TopUpRequest {

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Top-up amount must be at least 1.00")
        private BigDecimal amount;

        @NotBlank(message = "Currency is required")
        private String currency;

        @NotNull(message = "Payment method ID is required")
        private Long paymentMethodId;
    }

    // ── Transfer Request ──────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TransferRequest {

        @NotBlank(message = "Recipient username or email is required")
        private String recipientIdentifier;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        private BigDecimal amount;

        @NotBlank(message = "Currency is required")
        private String currency;

        @Size(max = 255)
        private String description;
    }
}
