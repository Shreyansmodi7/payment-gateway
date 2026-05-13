package com.paymentgateway.service;

import com.paymentgateway.dto.AuthDto;
import com.paymentgateway.exception.PaymentGatewayException;
import com.paymentgateway.model.User;
import com.paymentgateway.model.Wallet;
import com.paymentgateway.repository.UserRepository;
import com.paymentgateway.repository.WalletRepository;
import com.paymentgateway.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw PaymentGatewayException.conflict("Username '" + request.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw PaymentGatewayException.conflict("Email '" + request.getEmail() + "' is already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phoneNumber(request.getPhoneNumber())
                .role(User.Role.ROLE_USER)
                .active(true)
                .verified(false)
                .build();

        user = userRepository.save(user);

        // Auto-create a wallet for the new user
        Wallet wallet = Wallet.builder().user(user).build();
        walletRepository.save(wallet);

        log.info("Registered new user: {} (id={})", user.getUsername(), user.getId());

        String accessToken  = jwtTokenProvider.generateAccessToken(user);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user);

        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Transactional
    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsernameOrEmail(), request.getPassword()));

        User user = (User) auth.getPrincipal();
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        String accessToken  = jwtTokenProvider.generateAccessToken(user);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user);

        log.info("User logged in: {}", user.getUsername());
        return buildAuthResponse(user, accessToken, refreshToken);
    }

    public AuthDto.AuthResponse refreshToken(AuthDto.RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtTokenProvider.isValidTokenFormat(token)) {
            throw PaymentGatewayException.unauthorized("Invalid refresh token");
        }
        if (!"refresh".equals(jwtTokenProvider.extractTokenType(token))) {
            throw PaymentGatewayException.unauthorized("Token is not a refresh token");
        }
        if (jwtTokenProvider.isTokenExpired(token)) {
            throw PaymentGatewayException.unauthorized("Refresh token has expired. Please log in again.");
        }

        String username = jwtTokenProvider.extractUsername(token);
        User user = userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> PaymentGatewayException.notFound("User not found"));

        String newAccessToken  = jwtTokenProvider.generateAccessToken(user);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user);

        return buildAuthResponse(user, newAccessToken, newRefreshToken);
    }

    private AuthDto.AuthResponse buildAuthResponse(User user, String access, String refresh) {
        return AuthDto.AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpirationTime())
                .user(AuthDto.UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .role(user.getRole().name())
                        .build())
                .build();
    }
}
