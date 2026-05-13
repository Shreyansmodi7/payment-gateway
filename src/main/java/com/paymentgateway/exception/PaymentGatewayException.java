package com.paymentgateway.exception;

import org.springframework.http.HttpStatus;

public class PaymentGatewayException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public PaymentGatewayException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() { return status; }
    public String getErrorCode() { return errorCode; }

    // ── Convenience factories ─────────────────────────────────

    public static PaymentGatewayException notFound(String message) {
        return new PaymentGatewayException(message, HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
    }

    public static PaymentGatewayException badRequest(String message) {
        return new PaymentGatewayException(message, HttpStatus.BAD_REQUEST, "BAD_REQUEST");
    }

    public static PaymentGatewayException unauthorized(String message) {
        return new PaymentGatewayException(message, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }

    public static PaymentGatewayException conflict(String message) {
        return new PaymentGatewayException(message, HttpStatus.CONFLICT, "CONFLICT");
    }

    public static PaymentGatewayException paymentFailed(String message) {
        return new PaymentGatewayException(message, HttpStatus.PAYMENT_REQUIRED, "PAYMENT_FAILED");
    }

    public static PaymentGatewayException insufficientFunds() {
        return new PaymentGatewayException(
                "Insufficient wallet balance to complete this transaction",
                HttpStatus.PAYMENT_REQUIRED, "INSUFFICIENT_FUNDS");
    }
}
