package com.paymentgateway.dto;

import com.paymentgateway.model.PaymentMethod;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

public class WalletDto {

    // ── Add Payment Method ────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AddPaymentMethodRequest {

        @NotNull(message = "Method type is required")
        private PaymentMethod.MethodType methodType;

        // Card fields
        private String cardHolderName;

        @Pattern(regexp = "^[0-9]{13,19}$", message = "Invalid card number")
        private String cardNumber;      // will be masked before persisting

        @Pattern(regexp = "^(0[1-9]|1[0-2])/[0-9]{4}$", message = "Card expiry must be MM/YYYY")
        private String cardExpiry;

        @Pattern(regexp = "^[0-9]{3,4}$", message = "CVV must be 3 or 4 digits")
        private String cvv;             // never persisted

        // Bank account fields
        private String bankName;
        private String accountHolderName;
        private String accountNumber;   // will be masked
        private String routingNumber;

        // UPI / Wallet
        private String walletId;

        private boolean isDefault;
    }

    // ── Payment Method Response ───────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PaymentMethodResponse {
        private Long id;
        private String methodType;
        private String cardHolderName;
        private String maskedCardNumber;
        private String cardExpiry;
        private String cardBrand;
        private String bankName;
        private String maskedAccountNumber;
        private String walletId;
        private boolean isDefault;
        private boolean active;
    }

    // ── Wallet Balance Response ───────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class WalletResponse {
        private Long walletId;
        private BigDecimal balance;
        private BigDecimal lockedBalance;
        private BigDecimal availableBalance;
        private String currency;
    }
}
