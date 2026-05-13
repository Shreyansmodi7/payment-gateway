package com.paymentgateway.controller;

import com.paymentgateway.dto.ApiResponse;
import com.paymentgateway.dto.PaymentDto;
import com.paymentgateway.model.User;
import com.paymentgateway.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Payments", description = "Process payments, refunds, transfers, and top-ups")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/pay")
    @Operation(summary = "Process a payment using a saved payment method")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> processPayment(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.PaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.processPayment(user, request), "Payment initiated"));
    }

    @PostMapping("/topup")
    @Operation(summary = "Top up wallet balance using a saved payment method")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> topUp(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.TopUpRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.topUpWallet(user, request), "Wallet topped up successfully"));
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds to another user by username or email")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> transfer(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.TransferRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.transferFunds(user, request), "Transfer successful"));
    }

    @PostMapping("/refund")
    @Operation(summary = "Refund a completed transaction (full or partial)")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> refund(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.refundTransaction(user, request), "Refund processed"));
    }

    @GetMapping("/history")
    @Operation(summary = "Get paginated transaction history")
    public ResponseEntity<ApiResponse<Page<PaymentDto.TransactionSummary>>> getHistory(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getTransactionHistory(user, pageable)));
    }

    @GetMapping("/history/{transactionRef}")
    @Operation(summary = "Get details of a single transaction by reference")
    public ResponseEntity<ApiResponse<PaymentDto.TransactionSummary>> getTransaction(
            @AuthenticationPrincipal User user,
            @PathVariable String transactionRef) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getTransactionByRef(user, transactionRef)));
    }
}
