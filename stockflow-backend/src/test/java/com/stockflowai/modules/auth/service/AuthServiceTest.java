package com.stockflowai.modules.auth.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.security.JwtTokenProvider;
import com.stockflowai.common.security.UserPrincipal;
import com.stockflowai.modules.auth.dto.LoginRequest;
import com.stockflowai.modules.auth.dto.RegisterRequest;
import com.stockflowai.modules.auth.dto.TokenResponse;
import com.stockflowai.modules.auth.entity.Role;
import com.stockflowai.modules.auth.entity.User;
import com.stockflowai.modules.auth.repository.RoleRepository;
import com.stockflowai.modules.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider tokenProvider;
    @Mock private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    private Role adminRole;
    private User testUser;

    @BeforeEach
    void setUp() {
        adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setName(Role.RoleName.ROLE_ADMIN);
        adminRole.setPermissions(Set.of("ALL"));

        testUser = User.builder()
                .id("user-uuid-1")
                .username("testadmin")
                .email("admin@stockflow.com")
                .password("encoded_password")
                .role(adminRole)
                .active(true)
                .build();
    }

    @Nested
    @DisplayName("authenticateUser()")
    class AuthenticateUser {

        @Test
        @DisplayName("should return TokenResponse on valid credentials")
        void shouldReturnTokenOnValidCredentials() {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsernameOrEmail("testadmin");
            request.setPassword("password123");

            UserPrincipal principal = new UserPrincipal(testUser);
            Authentication authentication = mock(Authentication.class);
            given(authentication.getPrincipal()).willReturn(principal);
            given(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .willReturn(authentication);
            given(tokenProvider.generateToken(authentication)).willReturn("jwt-access-token");

            var refreshToken = new com.stockflowai.modules.auth.entity.RefreshToken();
            refreshToken.setToken("refresh-token-value");
            refreshToken.setUser(testUser);
            given(refreshTokenService.createRefreshToken(testUser.getId())).willReturn(refreshToken);

            // When
            TokenResponse response = authService.authenticateUser(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("jwt-access-token");
            assertThat(response.getRefreshToken()).isEqualTo("refresh-token-value");
            assertThat(response.getUsername()).isEqualTo("testadmin");
            assertThat(response.getRole()).isEqualTo("ROLE_ADMIN");

            then(authenticationManager).should().authenticate(any());
            then(tokenProvider).should().generateToken(authentication);
        }
    }

    @Nested
    @DisplayName("registerUser()")
    class RegisterUser {

        @Test
        @DisplayName("should register a new user successfully")
        void shouldRegisterNewUser() {
            // Given
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@stockflow.com");
            request.setPassword("securePass123");
            request.setRole("admin");

            given(userRepository.existsByUsername("newuser")).willReturn(false);
            given(userRepository.existsByEmail("new@stockflow.com")).willReturn(false);
            given(roleRepository.findByName(Role.RoleName.ROLE_ADMIN)).willReturn(Optional.of(adminRole));
            given(passwordEncoder.encode("securePass123")).willReturn("encoded_securePass123");
            given(userRepository.save(any(User.class))).willAnswer(invocation -> {
                User u = invocation.getArgument(0);
                u.setId("new-user-uuid");
                return u;
            });

            // When
            User registered = authService.registerUser(request);

            // Then
            assertThat(registered).isNotNull();
            assertThat(registered.getUsername()).isEqualTo("newuser");
            assertThat(registered.getEmail()).isEqualTo("new@stockflow.com");
            assertThat(registered.isActive()).isFalse(); // needs OTP
            assertThat(registered.getOtpCode()).isNotNull(); // OTP generated

            then(userRepository).should().save(any(User.class));
        }

        @Test
        @DisplayName("should throw BadRequestException if username is taken")
        void shouldThrowIfUsernameTaken() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("testadmin");
            request.setEmail("new@test.com");
            request.setPassword("pass");
            request.setRole("admin");

            given(userRepository.existsByUsername("testadmin")).willReturn(true);

            assertThatThrownBy(() -> authService.registerUser(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Username is already taken");
        }

        @Test
        @DisplayName("should throw BadRequestException if email is taken")
        void shouldThrowIfEmailTaken() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("uniqueuser");
            request.setEmail("admin@stockflow.com");
            request.setPassword("pass");
            request.setRole("admin");

            given(userRepository.existsByUsername("uniqueuser")).willReturn(false);
            given(userRepository.existsByEmail("admin@stockflow.com")).willReturn(true);

            assertThatThrownBy(() -> authService.registerUser(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Email Address already in use");
        }
    }

    @Nested
    @DisplayName("verifyOtp()")
    class VerifyOtp {

        @Test
        @DisplayName("should activate user on valid OTP")
        void shouldActivateUserOnValidOtp() {
            // Given
            testUser.setActive(false);
            testUser.setOtpCode("123456");
            testUser.setOtpExpiry(LocalDateTime.now().plusMinutes(3));

            given(userRepository.findByEmail("admin@stockflow.com")).willReturn(Optional.of(testUser));
            given(userRepository.save(any(User.class))).willAnswer(i -> i.getArgument(0));

            // When
            authService.verifyOtp("admin@stockflow.com", "123456");

            // Then
            assertThat(testUser.isActive()).isTrue();
            assertThat(testUser.getOtpCode()).isNull();
            then(userRepository).should().save(testUser);
        }

        @Test
        @DisplayName("should throw on invalid OTP code")
        void shouldThrowOnInvalidOtp() {
            testUser.setOtpCode("123456");
            testUser.setOtpExpiry(LocalDateTime.now().plusMinutes(3));
            given(userRepository.findByEmail("admin@stockflow.com")).willReturn(Optional.of(testUser));

            assertThatThrownBy(() -> authService.verifyOtp("admin@stockflow.com", "000000"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Invalid OTP");
        }

        @Test
        @DisplayName("should throw on expired OTP")
        void shouldThrowOnExpiredOtp() {
            testUser.setOtpCode("123456");
            testUser.setOtpExpiry(LocalDateTime.now().minusMinutes(1));
            given(userRepository.findByEmail("admin@stockflow.com")).willReturn(Optional.of(testUser));

            assertThatThrownBy(() -> authService.verifyOtp("admin@stockflow.com", "123456"))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("expired");
        }
    }
}
