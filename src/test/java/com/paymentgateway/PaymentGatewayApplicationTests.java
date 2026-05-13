package com.paymentgateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.dto.AuthDto;
import com.paymentgateway.dto.PaymentDto;
import com.paymentgateway.dto.WalletDto;
import com.paymentgateway.model.PaymentMethod;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Payment Gateway Integration Tests")
class PaymentGatewayApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static String accessToken;
    private static Long paymentMethodId;
    private static String transactionRef;

    // ── Auth Tests ────────────────────────────────────────────

    @Test @Order(1)
    @DisplayName("1. Register new user")
    void testRegister() throws Exception {
        AuthDto.RegisterRequest req = AuthDto.RegisterRequest.builder()
                .username("testuser_it")
                .email("testuser_it@example.com")
                .password("TestPass@123")
                .firstName("Test")
                .lastName("User")
                .build();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").exists());
    }

    @Test @Order(2)
    @DisplayName("2. Login and extract token")
    void testLogin() throws Exception {
        AuthDto.LoginRequest req = AuthDto.LoginRequest.builder()
                .usernameOrEmail("testuser_it")
                .password("TestPass@123")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(body).path("data").path("accessToken").asText();
        Assertions.assertFalse(accessToken.isBlank());
    }

    @Test @Order(3)
    @DisplayName("3. Login with wrong password returns 401")
    void testLoginFail() throws Exception {
        AuthDto.LoginRequest req = AuthDto.LoginRequest.builder()
                .usernameOrEmail("testuser_it")
                .password("WrongPassword")
                .build();

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    // ── Wallet Tests ──────────────────────────────────────────

    @Test @Order(4)
    @DisplayName("4. Get wallet balance")
    void testGetWallet() throws Exception {
        mockMvc.perform(get("/api/v1/wallet/balance")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").exists());
    }

    @Test @Order(5)
    @DisplayName("5. Add credit card payment method")
    void testAddPaymentMethod() throws Exception {
        WalletDto.AddPaymentMethodRequest req = WalletDto.AddPaymentMethodRequest.builder()
                .methodType(PaymentMethod.MethodType.CREDIT_CARD)
                .cardHolderName("Test User")
                .cardNumber("4111111111111111")
                .cardExpiry("12/2027")
                .cvv("123")
                .isDefault(true)
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/wallet/payment-methods")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maskedCardNumber").value("**** **** **** 1111"))
                .andExpect(jsonPath("$.data.cardBrand").value("VISA"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        paymentMethodId = objectMapper.readTree(body).path("data").path("id").asLong();
        Assertions.assertTrue(paymentMethodId > 0);
    }

    @Test @Order(6)
    @DisplayName("6. Top-up wallet via payment method")
    void testTopUp() throws Exception {
        PaymentDto.TopUpRequest req = PaymentDto.TopUpRequest.builder()
                .amount(new BigDecimal("500.00"))
                .currency("USD")
                .paymentMethodId(paymentMethodId)
                .build();

        mockMvc.perform(post("/api/v1/payments/topup")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test @Order(7)
    @DisplayName("7. Process a payment")
    void testPayment() throws Exception {
        PaymentDto.PaymentRequest req = PaymentDto.PaymentRequest.builder()
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .paymentMethodId(paymentMethodId)
                .description("Test payment")
                .merchantName("Test Shop")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/payments/pay")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transactionRef").exists())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        transactionRef = objectMapper.readTree(body).path("data").path("transactionRef").asText();
        Assertions.assertFalse(transactionRef.isBlank());
    }

    @Test @Order(8)
    @DisplayName("8. Get transaction history")
    void testTransactionHistory() throws Exception {
        mockMvc.perform(get("/api/v1/payments/history")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test @Order(9)
    @DisplayName("9. Unauthenticated request returns 403/401")
    void testUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/wallet/balance"))
                .andExpect(status().is4xxClientError());
    }
}
