package com.paymentgateway.util;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class PaymentUtils {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHANUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private PaymentUtils() {}

    // ── Transaction Reference ─────────────────────────────────

    public static String generateTransactionRef() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomPart = randomAlphaNum(6);
        return "TXN-" + datePart + "-" + randomPart;
    }

    private static String randomAlphaNum(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }

    // ── Card Utilities ────────────────────────────────────────

    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) return "****";
        String digits = cardNumber.replaceAll("\\s+", "");
        return "**** **** **** " + digits.substring(digits.length() - 4);
    }

    public static String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 4) return "****";
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }

    public static String detectCardBrand(String cardNumber) {
        if (cardNumber == null) return "UNKNOWN";
        String digits = cardNumber.replaceAll("\\s+", "");
        if (digits.matches("^4[0-9]{12}(?:[0-9]{3})?$"))           return "VISA";
        if (digits.matches("^5[1-5][0-9]{14}$"))                    return "MASTERCARD";
        if (digits.matches("^3[47][0-9]{13}$"))                     return "AMEX";
        if (digits.matches("^6(?:011|5[0-9]{2})[0-9]{12}$"))        return "DISCOVER";
        if (digits.matches("^(?:2131|1800|35\\d{3})\\d{11}$"))      return "JCB";
        return "UNKNOWN";
    }

    // ── Fee Calculation ───────────────────────────────────────
    // Flat 1.5% processing fee (configurable in future)
    public static java.math.BigDecimal calculateFee(java.math.BigDecimal amount) {
        return amount.multiply(new java.math.BigDecimal("0.015"))
                     .setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
