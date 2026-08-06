package com.stockflowai.modules.auth.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.security.JwtTokenProvider;
import com.stockflowai.common.security.UserPrincipal;
import com.stockflowai.modules.auth.dto.*;
import com.stockflowai.modules.auth.entity.Role;
import com.stockflowai.modules.auth.entity.User;
import com.stockflowai.modules.auth.repository.RoleRepository;
import com.stockflowai.modules.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public TokenResponse authenticateUser(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsernameOrEmail(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        var refreshToken = refreshTokenService.createRefreshToken(userPrincipal.getId());

        return TokenResponse.builder()
                .accessToken(jwt)
                .refreshToken(refreshToken.getToken())
                .username(userPrincipal.getUsername())
                .email(userPrincipal.getEmail())
                .role(userPrincipal.getUser().getRole().getName().name())
                .permissions(userPrincipal.getUser().getRole().getPermissions())
                .build();
    }

    @Transactional
    public User registerUser(RegisterRequest registerRequest) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new BadRequestException("Username is already taken!");
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new BadRequestException("Email Address already in use!");
        }

        // Map role name string to DB Role
        Role.RoleName roleNameEnum = Role.RoleName.valueOf("ROLE_" + registerRequest.getRole().toUpperCase());
        Role role = roleRepository.findByName(roleNameEnum)
                .orElseThrow(() -> new BadRequestException("User Role not set."));

        User user = User.builder()
                .username(registerRequest.getUsername())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(role)
                .active(false) // Needs OTP confirmation to activate
                .build();

        generateAndSendOtp(user);
        return userRepository.save(user);
    }

    public TokenResponse refreshAccessToken(TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshTokenService::verifyExpiration)
                .map(com.stockflowai.modules.auth.entity.RefreshToken::getUser)
                .map(user -> {
                    String token = tokenProvider.generateTokenFromUserId(user.getId());
                    return TokenResponse.builder()
                            .accessToken(token)
                            .refreshToken(requestRefreshToken)
                            .username(user.getUsername())
                            .email(user.getEmail())
                            .role(user.getRole().getName().name())
                            .permissions(user.getRole().getPermissions())
                            .build();
                })
                .orElseThrow(() -> new BadRequestException("Refresh token is not in database!"));
    }

    @Transactional
    public void verifyOtp(String email, String otpCode) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found with email: " + email));

        if (user.getOtpCode() == null || !user.getOtpCode().equals(otpCode)) {
            throw new BadRequestException("Invalid OTP Code");
        }

        if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("OTP Code has expired");
        }

        // Activate User
        user.setActive(true);
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);
    }

    @Transactional
    public void generateAndSendOtp(User user) {
        String otp = String.format("%06d", new Random().nextInt(999999));
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        
        // In production, send a real email. For now, log to console (MailHog capture via logs)
        log.info("--------------------------------------------------");
        log.info("Verification Code for user {}: {}", user.getUsername(), otp);
        log.info("--------------------------------------------------");
    }
}
