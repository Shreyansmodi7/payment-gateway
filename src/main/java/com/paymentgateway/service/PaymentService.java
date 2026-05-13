package com.paymentgateway.service;

import com.paymentgateway.dto.PaymentDto;
import com.paymentgateway.exception.PaymentGatewayException;
import com.paymentgateway.model.*;
import com.paymentgateway.repository.PaymentMethodRepository;
import com.paymentgateway.repository.TransactionRepository;
import com.paymentgateway.repository.UserRepository;
import com.paymentgateway.repository.WalletRepository;
import com.paymentgateway.util.PaymentUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final TransactionRepository transactionRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;

    // ── Process Payment ───────────────────────────────────────

    @Transactional
    public PaymentDto.PaymentResponse processPayment(User user, PaymentDto.PaymentRequest req) {
        PaymentMethod pm = paymentMethodRepository.findByIdAndUserId(req.getPaymentMethodId(), user.getId())
                .orElseThrow(() -> PaymentGatewayException.notFound("Payment method not found or does not belong to you"));

        if (!pm.isActive()) {
            throw PaymentGatewayException.badRequest("Payment method is inactive");
        }

        BigDecimal fee    = PaymentUtils.calculateFee(req.getAmount());
        BigDecimal net    = req.getAmount().subtract(fee);
        String txnRef     = PaymentUtils.generateTransactionRef();

        Transaction txn = Transaction.builder()
                .transactionRef(txnRef)
                .user(user)
                .paymentMethod(pm)
                .amount(req.getAmount())
                .currency(req.getCurrency())
                .feeAmount(fee)
                .netAmount(net)
                .transactionType(Transaction.TransactionType.PAYMENT)
                .status(Transaction.TransactionStatus.PROCESSING)
                .description(req.getDescription())
                .merchantName(req.getMerchantName())
                .merchantRef(req.getMerchantRef())
                .build();

        txn = transactionRepository.save(txn);

        // Simulate gateway call asynchronously & finalize
        finalizePayment(txn.getId());

        return toPaymentResponse(transactionRepository.findById(txn.getId()).orElse(txn),
                "Payment initiated. Status: PROCESSING");
    }

    // ── Top-Up Wallet ─────────────────────────────────────────

    @Transactional
    public PaymentDto.PaymentResponse topUpWallet(User user, PaymentDto.TopUpRequest req) {
        PaymentMethod pm = paymentMethodRepository.findByIdAndUserId(req.getPaymentMethodId(), user.getId())
                .orElseThrow(() -> PaymentGatewayException.notFound("Payment method not found"));

        String txnRef  = PaymentUtils.generateTransactionRef();
        BigDecimal fee = PaymentUtils.calculateFee(req.getAmount());

        Transaction txn = Transaction.builder()
                .transactionRef(txnRef)
                .user(user)
                .paymentMethod(pm)
                .amount(req.getAmount())
                .currency(req.getCurrency())
                .feeAmount(fee)
                .netAmount(req.getAmount().subtract(fee))
                .transactionType(Transaction.TransactionType.TOP_UP)
                .status(Transaction.TransactionStatus.PROCESSING)
                .description("Wallet top-up")
                .build();

        txn = transactionRepository.save(txn);

        // Credit wallet
        Wallet wallet = walletService.getWalletForUpdate(user);
        wallet.setBalance(wallet.getBalance().add(req.getAmount()));
        walletRepository.save(wallet);

        txn.setStatus(Transaction.TransactionStatus.COMPLETED);
        txn.setCompletedAt(LocalDateTime.now());
        txn.setGatewayRef("GW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        transactionRepository.save(txn);

        log.info("Wallet top-up: user={} amount={} currency={}", user.getUsername(), req.getAmount(), req.getCurrency());
        return toPaymentResponse(txn, "Wallet top-up successful");
    }

    // ── Peer Transfer ─────────────────────────────────────────

    @Transactional
    public PaymentDto.PaymentResponse transferFunds(User sender, PaymentDto.TransferRequest req) {
        User recipient = userRepository.findByUsernameOrEmail(
                req.getRecipientIdentifier(), req.getRecipientIdentifier())
                .orElseThrow(() -> PaymentGatewayException.notFound("Recipient not found: " + req.getRecipientIdentifier()));

        if (recipient.getId().equals(sender.getId())) {
            throw PaymentGatewayException.badRequest("Cannot transfer funds to yourself");
        }

        Wallet senderWallet = walletService.getWalletForUpdate(sender);
        if (senderWallet.getAvailableBalance().compareTo(req.getAmount()) < 0) {
            throw PaymentGatewayException.insufficientFunds();
        }

        Wallet recipientWallet = walletService.getOrCreateWallet(recipient);

        // Debit sender
        senderWallet.setBalance(senderWallet.getBalance().subtract(req.getAmount()));
        walletRepository.save(senderWallet);

        // Credit recipient
        recipientWallet.setBalance(recipientWallet.getBalance().add(req.getAmount()));
        walletRepository.save(recipientWallet);

        String txnRef = PaymentUtils.generateTransactionRef();
        Transaction txn = Transaction.builder()
                .transactionRef(txnRef)
                .user(sender)
                .amount(req.getAmount())
                .currency(req.getCurrency())
                .feeAmount(BigDecimal.ZERO)
                .netAmount(req.getAmount())
                .transactionType(Transaction.TransactionType.TRANSFER)
                .status(Transaction.TransactionStatus.COMPLETED)
                .description(req.getDescription() != null ? req.getDescription()
                        : "Transfer to " + recipient.getUsername())
                .completedAt(LocalDateTime.now())
                .build();

        transactionRepository.save(txn);

        log.info("Transfer: {} -> {} amount={}", sender.getUsername(), recipient.getUsername(), req.getAmount());
        return toPaymentResponse(txn, "Transfer completed successfully");
    }

    // ── Refund ────────────────────────────────────────────────

    @Transactional
    public PaymentDto.PaymentResponse refundTransaction(User user, PaymentDto.RefundRequest req) {
        Transaction original = transactionRepository.findByTransactionRef(req.getTransactionRef())
                .orElseThrow(() -> PaymentGatewayException.notFound("Transaction not found: " + req.getTransactionRef()));

        if (!original.getUser().getId().equals(user.getId())) {
            throw PaymentGatewayException.unauthorized("Transaction does not belong to you");
        }
        if (original.getStatus() != Transaction.TransactionStatus.COMPLETED) {
            throw PaymentGatewayException.badRequest(
                    "Only COMPLETED transactions can be refunded. Current status: " + original.getStatus());
        }
        if (original.getTransactionType() == Transaction.TransactionType.REFUND) {
            throw PaymentGatewayException.badRequest("Cannot refund a refund transaction");
        }

        BigDecimal refundAmount = (req.getAmount() != null && req.getAmount().compareTo(BigDecimal.ZERO) > 0)
                ? req.getAmount() : original.getAmount();

        if (refundAmount.compareTo(original.getAmount()) > 0) {
            throw PaymentGatewayException.badRequest(
                    "Refund amount ($" + refundAmount + ") cannot exceed original amount ($" + original.getAmount() + ")");
        }

        // Mark original as refunded
        original.setStatus(Transaction.TransactionStatus.REFUNDED);
        transactionRepository.save(original);

        // Credit wallet
        Wallet wallet = walletService.getWalletForUpdate(user);
        wallet.setBalance(wallet.getBalance().add(refundAmount));
        walletRepository.save(wallet);

        // Create refund transaction record
        String refundRef = PaymentUtils.generateTransactionRef().replace("TXN-", "RFD-");
        Transaction refundTxn = Transaction.builder()
                .transactionRef(refundRef)
                .user(user)
                .amount(refundAmount)
                .currency(original.getCurrency())
                .feeAmount(BigDecimal.ZERO)
                .netAmount(refundAmount)
                .transactionType(Transaction.TransactionType.REFUND)
                .status(Transaction.TransactionStatus.COMPLETED)
                .description("Refund for " + req.getTransactionRef()
                        + (req.getReason() != null ? " - " + req.getReason() : ""))
                .completedAt(LocalDateTime.now())
                .merchantRef(original.getTransactionRef())
                .build();

        transactionRepository.save(refundTxn);

        log.info("Refund processed: original={} refund={} amount={}", req.getTransactionRef(), refundRef, refundAmount);
        return toPaymentResponse(refundTxn, "Refund of $" + refundAmount + " processed successfully");
    }

    // ── Transaction History ───────────────────────────────────

    @Transactional(readOnly = true)
    public Page<PaymentDto.TransactionSummary> getTransactionHistory(User user, Pageable pageable) {
        return transactionRepository.findByUserIdOrderByInitiatedAtDesc(user.getId(), pageable)
                .map(this::toTransactionSummary);
    }

    @Transactional(readOnly = true)
    public PaymentDto.TransactionSummary getTransactionByRef(User user, String ref) {
        Transaction txn = transactionRepository.findByTransactionRef(ref)
                .orElseThrow(() -> PaymentGatewayException.notFound("Transaction not found: " + ref));
        if (!txn.getUser().getId().equals(user.getId())) {
            throw PaymentGatewayException.unauthorized("Access denied to this transaction");
        }
        return toTransactionSummary(txn);
    }

    // ── Gateway Simulation (Async) ────────────────────────────

    @Async
    public void finalizePayment(Long txnId) {
        try {
            Thread.sleep(500); // Simulate network latency
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        transactionRepository.findById(txnId).ifPresent(txn -> {
            // 95% success rate simulation
            boolean success = Math.random() < 0.95;
            txn.setStatus(success
                    ? Transaction.TransactionStatus.COMPLETED
                    : Transaction.TransactionStatus.FAILED);
            txn.setGatewayRef("GW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            if (!success) txn.setFailureReason("Declined by issuing bank");
            txn.setCompletedAt(LocalDateTime.now());
            transactionRepository.save(txn);
            log.info("Payment finalized: txnRef={} status={}", txn.getTransactionRef(), txn.getStatus());
        });
    }

    // ── Scheduled: Expire stale PROCESSING transactions ───────

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void expireStalePendingTransactions() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(30);
        transactionRepository
                .findByStatusAndInitiatedAtBefore(Transaction.TransactionStatus.PROCESSING, cutoff)
                .forEach(txn -> {
                    txn.setStatus(Transaction.TransactionStatus.FAILED);
                    txn.setFailureReason("Transaction timed out");
                    transactionRepository.save(txn);
                    log.warn("Expired stale transaction: {}", txn.getTransactionRef());
                });
    }

    // ── Mappers ───────────────────────────────────────────────

    private PaymentDto.PaymentResponse toPaymentResponse(Transaction txn, String message) {
        return PaymentDto.PaymentResponse.builder()
                .transactionRef(txn.getTransactionRef())
                .status(txn.getStatus().name())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .feeAmount(txn.getFeeAmount())
                .netAmount(txn.getNetAmount())
                .description(txn.getDescription())
                .merchantName(txn.getMerchantName())
                .gatewayRef(txn.getGatewayRef())
                .initiatedAt(txn.getInitiatedAt())
                .completedAt(txn.getCompletedAt())
                .message(message)
                .build();
    }

    public PaymentDto.TransactionSummary toTransactionSummary(Transaction txn) {
        String pmDisplay = null;
        if (txn.getPaymentMethod() != null) {
            PaymentMethod pm = txn.getPaymentMethod();
            pmDisplay = pm.getMaskedCardNumber() != null
                    ? pm.getCardBrand() + " " + pm.getMaskedCardNumber()
                    : pm.getMethodType().name();
        }
        return PaymentDto.TransactionSummary.builder()
                .id(txn.getId())
                .transactionRef(txn.getTransactionRef())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .feeAmount(txn.getFeeAmount())
                .netAmount(txn.getNetAmount())
                .status(txn.getStatus().name())
                .transactionType(txn.getTransactionType().name())
                .description(txn.getDescription())
                .merchantName(txn.getMerchantName())
                .paymentMethod(pmDisplay)
                .initiatedAt(txn.getInitiatedAt())
                .completedAt(txn.getCompletedAt())
                .build();
    }
}
