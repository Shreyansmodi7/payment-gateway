package com.paymentgateway.service;

import com.paymentgateway.dto.WalletDto;
import com.paymentgateway.exception.PaymentGatewayException;
import com.paymentgateway.model.PaymentMethod;
import com.paymentgateway.model.User;
import com.paymentgateway.model.Wallet;
import com.paymentgateway.repository.PaymentMethodRepository;
import com.paymentgateway.repository.WalletRepository;
import com.paymentgateway.util.PaymentUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final PaymentMethodRepository paymentMethodRepository;

    // ── Wallet Balance ────────────────────────────────────────

    @Transactional(readOnly = true)
    public WalletDto.WalletResponse getWallet(User user) {
        Wallet wallet = getOrCreateWallet(user);
        return toWalletResponse(wallet);
    }

    // ── Payment Methods ───────────────────────────────────────

    @Transactional
    public WalletDto.PaymentMethodResponse addPaymentMethod(User user,
                                                            WalletDto.AddPaymentMethodRequest req) {
        PaymentMethod.MethodType type = req.getMethodType();
        PaymentMethod pm = PaymentMethod.builder()
                .user(user)
                .methodType(type)
                .isDefault(req.isDefault())
                .build();

        switch (type) {
            case CREDIT_CARD, DEBIT_CARD -> {
                if (req.getCardNumber() == null || req.getCardExpiry() == null
                        || req.getCardHolderName() == null) {
                    throw PaymentGatewayException.badRequest(
                            "Card number, expiry, and holder name are required for card payment methods");
                }
                pm.setCardHolderName(req.getCardHolderName());
                pm.setMaskedCardNumber(PaymentUtils.maskCardNumber(req.getCardNumber()));
                pm.setCardExpiry(req.getCardExpiry());
                pm.setCardBrand(PaymentUtils.detectCardBrand(req.getCardNumber()));
            }
            case BANK_TRANSFER, NET_BANKING -> {
                if (req.getAccountNumber() == null || req.getBankName() == null) {
                    throw PaymentGatewayException.badRequest(
                            "Account number and bank name are required for bank transfer");
                }
                pm.setBankName(req.getBankName());
                pm.setAccountHolderName(req.getAccountHolderName());
                pm.setMaskedAccountNumber(PaymentUtils.maskAccountNumber(req.getAccountNumber()));
                pm.setRoutingNumber(req.getRoutingNumber());
            }
            case UPI, WALLET -> {
                if (req.getWalletId() == null) {
                    throw PaymentGatewayException.badRequest("Wallet ID / UPI ID is required");
                }
                pm.setWalletId(req.getWalletId());
            }
        }

        // If new one is default, remove default flag from others
        if (req.isDefault()) {
            paymentMethodRepository.findByUserIdAndIsDefaultTrue(user.getId())
                    .ifPresent(existing -> {
                        existing.setDefault(false);
                        paymentMethodRepository.save(existing);
                    });
        }

        PaymentMethod saved = paymentMethodRepository.save(pm);
        log.info("Added payment method {} for user {}", type, user.getUsername());
        return toPaymentMethodResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WalletDto.PaymentMethodResponse> getPaymentMethods(User user) {
        return paymentMethodRepository.findByUserIdAndActiveTrue(user.getId())
                .stream().map(this::toPaymentMethodResponse).collect(Collectors.toList());
    }

    @Transactional
    public void deletePaymentMethod(User user, Long pmId) {
        PaymentMethod pm = paymentMethodRepository.findByIdAndUserId(pmId, user.getId())
                .orElseThrow(() -> PaymentGatewayException.notFound("Payment method not found"));
        pm.setActive(false);
        paymentMethodRepository.save(pm);
    }

    @Transactional
    public WalletDto.PaymentMethodResponse setDefaultPaymentMethod(User user, Long pmId) {
        // Remove existing default
        paymentMethodRepository.findByUserIdAndIsDefaultTrue(user.getId())
                .ifPresent(existing -> {
                    existing.setDefault(false);
                    paymentMethodRepository.save(existing);
                });

        PaymentMethod pm = paymentMethodRepository.findByIdAndUserId(pmId, user.getId())
                .orElseThrow(() -> PaymentGatewayException.notFound("Payment method not found"));
        pm.setDefault(true);
        return toPaymentMethodResponse(paymentMethodRepository.save(pm));
    }

    // ── Internal helpers ──────────────────────────────────────

    public Wallet getOrCreateWallet(User user) {
        return walletRepository.findByUserId(user.getId()).orElseGet(() -> {
            Wallet w = Wallet.builder().user(user).build();
            return walletRepository.save(w);
        });
    }

    public Wallet getWalletForUpdate(User user) {
        return walletRepository.findByUserIdForUpdate(user.getId())
                .orElseThrow(() -> PaymentGatewayException.notFound("Wallet not found for user"));
    }

    // ── Mappers ───────────────────────────────────────────────

    public WalletDto.WalletResponse toWalletResponse(Wallet w) {
        return WalletDto.WalletResponse.builder()
                .walletId(w.getId())
                .balance(w.getBalance())
                .lockedBalance(w.getLockedBalance())
                .availableBalance(w.getAvailableBalance())
                .currency(w.getCurrency())
                .build();
    }

    public WalletDto.PaymentMethodResponse toPaymentMethodResponse(PaymentMethod pm) {
        return WalletDto.PaymentMethodResponse.builder()
                .id(pm.getId())
                .methodType(pm.getMethodType().name())
                .cardHolderName(pm.getCardHolderName())
                .maskedCardNumber(pm.getMaskedCardNumber())
                .cardExpiry(pm.getCardExpiry())
                .cardBrand(pm.getCardBrand())
                .bankName(pm.getBankName())
                .maskedAccountNumber(pm.getMaskedAccountNumber())
                .walletId(pm.getWalletId())
                .isDefault(pm.isDefault())
                .active(pm.isActive())
                .build();
    }
}
