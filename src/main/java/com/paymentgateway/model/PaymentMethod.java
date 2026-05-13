package com.paymentgateway.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment_methods")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class PaymentMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "method_type", nullable = false)
    private MethodType methodType;

    // Card details (masked)
    @Column(name = "card_holder_name", length = 100)
    private String cardHolderName;

    @Column(name = "masked_card_number", length = 20)
    private String maskedCardNumber;

    @Column(name = "card_expiry", length = 7)
    private String cardExpiry;  // MM/YYYY

    @Column(name = "card_brand", length = 20)
    private String cardBrand;   // VISA, MASTERCARD, AMEX

    // Bank account details
    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "account_holder_name", length = 100)
    private String accountHolderName;

    @Column(name = "masked_account_number", length = 20)
    private String maskedAccountNumber;

    @Column(name = "routing_number", length = 20)
    private String routingNumber;

    // UPI / Wallet
    @Column(name = "wallet_id", length = 100)
    private String walletId;

    @Column(name = "is_default")
    @Builder.Default
    private boolean isDefault = false;

    @Column(name = "is_active")
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum MethodType {
        CREDIT_CARD,
        DEBIT_CARD,
        BANK_TRANSFER,
        UPI,
        WALLET,
        NET_BANKING
    }
}
