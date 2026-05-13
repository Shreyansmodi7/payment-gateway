package com.paymentgateway.controller;

import com.paymentgateway.dto.ApiResponse;
import com.paymentgateway.dto.WalletDto;
import com.paymentgateway.model.User;
import com.paymentgateway.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Wallet", description = "Wallet balance and payment method management")
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/balance")
    @Operation(summary = "Get current wallet balance")
    public ResponseEntity<ApiResponse<WalletDto.WalletResponse>> getBalance(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(walletService.getWallet(user)));
    }

    @GetMapping("/payment-methods")
    @Operation(summary = "List all active payment methods")
    public ResponseEntity<ApiResponse<List<WalletDto.PaymentMethodResponse>>> getPaymentMethods(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(walletService.getPaymentMethods(user)));
    }

    @PostMapping("/payment-methods")
    @Operation(summary = "Add a new payment method (card, bank, UPI, wallet)")
    public ResponseEntity<ApiResponse<WalletDto.PaymentMethodResponse>> addPaymentMethod(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody WalletDto.AddPaymentMethodRequest request) {
        WalletDto.PaymentMethodResponse pm = walletService.addPaymentMethod(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(pm, "Payment method added successfully"));
    }

    @PatchMapping("/payment-methods/{id}/set-default")
    @Operation(summary = "Set a payment method as default")
    public ResponseEntity<ApiResponse<WalletDto.PaymentMethodResponse>> setDefault(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                walletService.setDefaultPaymentMethod(user, id), "Default payment method updated"));
    }

    @DeleteMapping("/payment-methods/{id}")
    @Operation(summary = "Remove (soft-delete) a payment method")
    public ResponseEntity<ApiResponse<Void>> deletePaymentMethod(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        walletService.deletePaymentMethod(user, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Payment method removed successfully"));
    }
}
