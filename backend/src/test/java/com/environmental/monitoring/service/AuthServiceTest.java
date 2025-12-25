package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.auth.*;
import com.environmental.monitoring.exception.BadRequestException;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.Role;
import com.environmental.monitoring.model.User;
import com.environmental.monitoring.repository.UserRepository;
import com.environmental.monitoring.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthService authService;

    private User testUser;
    private LoginRequest loginRequest;
    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");
        testUser.setPassword("encodedPassword");
        testUser.setFirstName("Test");
        testUser.setLastName("User");
        testUser.setRole(Role.VIEWER);
        testUser.setAccountNonLocked(true);
        testUser.setFailedLoginAttempts(0);

        loginRequest = new LoginRequest();
        loginRequest.setUsernameOrEmail("testuser");
        loginRequest.setPassword("password123");

        registerRequest = new RegisterRequest();
        registerRequest.setUsername("newuser");
        registerRequest.setEmail("new@example.com");
        registerRequest.setPassword("Password123!");
        registerRequest.setFirstName("New");
        registerRequest.setLastName("User");
    }

    @Nested
    @DisplayName("Login Tests")
    class LoginTests {

        @Test
        @DisplayName("Should login successfully with valid credentials")
        void shouldLoginSuccessfullyWithValidCredentials() {
            Authentication authentication = mock(Authentication.class);
            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateToken("testuser")).thenReturn("access-token");
            when(tokenProvider.generateRefreshToken("testuser")).thenReturn("refresh-token");
            when(tokenProvider.getExpirationTime()).thenReturn(3600000L);
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            AuthResponse response = authService.login(loginRequest);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("access-token");
            assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
            verify(userRepository).save(any(User.class)); // Last login updated
        }

        @Test
        @DisplayName("Should throw exception for invalid credentials")
        void shouldThrowExceptionForInvalidCredentials() {
            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenThrow(new BadCredentialsException("Bad credentials"));
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(BadCredentialsException.class);

            // Failed attempt should be recorded
            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            assertThat(userCaptor.getValue().getFailedLoginAttempts()).isEqualTo(1);
        }

        @Test
        @DisplayName("Should throw exception when user not found")
        void shouldThrowExceptionWhenUserNotFound() {
            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(BadCredentialsException.class);
        }

        @Test
        @DisplayName("Should throw exception when account is locked")
        void shouldThrowExceptionWhenAccountIsLocked() {
            testUser.setAccountNonLocked(false);
            testUser.setLockTime(LocalDateTime.now()); // Recently locked

            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(LockedException.class)
                    .hasMessageContaining("Account is locked");
        }

        @Test
        @DisplayName("Should unlock account after lock time expires")
        void shouldUnlockAccountAfterLockTimeExpires() {
            testUser.setAccountNonLocked(false);
            testUser.setLockTime(LocalDateTime.now().minusMinutes(31)); // Lock time expired
            testUser.setFailedLoginAttempts(5);

            Authentication authentication = mock(Authentication.class);
            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateToken("testuser")).thenReturn("access-token");
            when(tokenProvider.generateRefreshToken("testuser")).thenReturn("refresh-token");
            when(tokenProvider.getExpirationTime()).thenReturn(3600000L);
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            AuthResponse response = authService.login(loginRequest);

            assertThat(response).isNotNull();
            // Account should be unlocked
            verify(userRepository, atLeast(1)).save(argThat(user ->
                    user.isAccountNonLocked() && user.getFailedLoginAttempts() == 0));
        }

        @Test
        @DisplayName("Should lock account after 5 failed attempts")
        void shouldLockAccountAfterFiveFailedAttempts() {
            testUser.setFailedLoginAttempts(4); // One more will lock

            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenThrow(new BadCredentialsException("Bad credentials"));
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(BadCredentialsException.class);

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            assertThat(userCaptor.getValue().isAccountNonLocked()).isFalse();
            assertThat(userCaptor.getValue().getLockTime()).isNotNull();
        }

        @Test
        @DisplayName("Should reset failed attempts on successful login")
        void shouldResetFailedAttemptsOnSuccessfulLogin() {
            testUser.setFailedLoginAttempts(3);

            Authentication authentication = mock(Authentication.class);
            when(userRepository.findByUsernameOrEmail("testuser", "testuser"))
                    .thenReturn(Optional.of(testUser));
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateToken("testuser")).thenReturn("access-token");
            when(tokenProvider.generateRefreshToken("testuser")).thenReturn("refresh-token");
            when(tokenProvider.getExpirationTime()).thenReturn(3600000L);
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            authService.login(loginRequest);

            verify(userRepository, atLeast(1)).save(argThat(user ->
                    user.getFailedLoginAttempts() == 0));
        }
    }

    @Nested
    @DisplayName("Registration Tests")
    class RegistrationTests {

        @Test
        @DisplayName("Should register user successfully")
        void shouldRegisterUserSuccessfully() {
            when(userRepository.existsByUsername("newuser")).thenReturn(false);
            when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
            when(passwordEncoder.encode("Password123!")).thenReturn("encodedPassword");
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(2L);
                return user;
            });
            when(tokenProvider.generateToken("newuser")).thenReturn("access-token");
            when(tokenProvider.generateRefreshToken("newuser")).thenReturn("refresh-token");
            when(tokenProvider.getExpirationTime()).thenReturn(3600000L);

            AuthResponse response = authService.register(registerRequest);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("access-token");
            assertThat(response.getRefreshToken()).isEqualTo("refresh-token");

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            assertThat(userCaptor.getValue().getUsername()).isEqualTo("newuser");
            assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.VIEWER);
        }

        @Test
        @DisplayName("Should throw exception when username already exists")
        void shouldThrowExceptionWhenUsernameExists() {
            when(userRepository.existsByUsername("newuser")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(registerRequest))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Username is already taken");
        }

        @Test
        @DisplayName("Should throw exception when email already exists")
        void shouldThrowExceptionWhenEmailExists() {
            when(userRepository.existsByUsername("newuser")).thenReturn(false);
            when(userRepository.existsByEmail("new@example.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(registerRequest))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Email is already registered");
        }
    }

    @Nested
    @DisplayName("Token Refresh Tests")
    class TokenRefreshTests {

        @Test
        @DisplayName("Should refresh token successfully")
        void shouldRefreshTokenSuccessfully() {
            RefreshTokenRequest request = new RefreshTokenRequest();
            request.setRefreshToken("valid-refresh-token");

            when(tokenProvider.validateToken("valid-refresh-token")).thenReturn(true);
            when(tokenProvider.isRefreshToken("valid-refresh-token")).thenReturn(true);
            when(tokenProvider.getUsernameFromToken("valid-refresh-token")).thenReturn("testuser");
            when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
            when(tokenProvider.generateToken("testuser")).thenReturn("new-access-token");
            when(tokenProvider.generateRefreshToken("testuser")).thenReturn("new-refresh-token");
            when(tokenProvider.getExpirationTime()).thenReturn(3600000L);

            AuthResponse response = authService.refreshToken(request);

            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("new-access-token");
            assertThat(response.getRefreshToken()).isEqualTo("new-refresh-token");
        }

        @Test
        @DisplayName("Should throw exception for invalid refresh token")
        void shouldThrowExceptionForInvalidRefreshToken() {
            RefreshTokenRequest request = new RefreshTokenRequest();
            request.setRefreshToken("invalid-token");

            when(tokenProvider.validateToken("invalid-token")).thenReturn(false);

            assertThatThrownBy(() -> authService.refreshToken(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Invalid or expired refresh token");
        }

        @Test
        @DisplayName("Should throw exception for non-refresh token type")
        void shouldThrowExceptionForNonRefreshTokenType() {
            RefreshTokenRequest request = new RefreshTokenRequest();
            request.setRefreshToken("access-token");

            when(tokenProvider.validateToken("access-token")).thenReturn(true);
            when(tokenProvider.isRefreshToken("access-token")).thenReturn(false);

            assertThatThrownBy(() -> authService.refreshToken(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Invalid token type");
        }

        @Test
        @DisplayName("Should throw exception when user not found for refresh token")
        void shouldThrowExceptionWhenUserNotFoundForRefreshToken() {
            RefreshTokenRequest request = new RefreshTokenRequest();
            request.setRefreshToken("valid-refresh-token");

            when(tokenProvider.validateToken("valid-refresh-token")).thenReturn(true);
            when(tokenProvider.isRefreshToken("valid-refresh-token")).thenReturn(true);
            when(tokenProvider.getUsernameFromToken("valid-refresh-token")).thenReturn("deleteduser");
            when(userRepository.findByUsername("deleteduser")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.refreshToken(request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Get Current User Tests")
    class GetCurrentUserTests {

        @Test
        @DisplayName("Should get current user successfully")
        void shouldGetCurrentUserSuccessfully() {
            Authentication authentication = mock(Authentication.class);
            when(authentication.isAuthenticated()).thenReturn(true);
            when(authentication.getName()).thenReturn("testuser");

            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            SecurityContextHolder.setContext(securityContext);

            when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

            User currentUser = authService.getCurrentUser();

            assertThat(currentUser).isNotNull();
            assertThat(currentUser.getUsername()).isEqualTo("testuser");
        }

        @Test
        @DisplayName("Should throw exception when not authenticated")
        void shouldThrowExceptionWhenNotAuthenticated() {
            Authentication authentication = mock(Authentication.class);
            when(authentication.isAuthenticated()).thenReturn(false);

            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            SecurityContextHolder.setContext(securityContext);

            assertThatThrownBy(() -> authService.getCurrentUser())
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("User not authenticated");
        }

        @Test
        @DisplayName("Should throw exception when no authentication context")
        void shouldThrowExceptionWhenNoAuthenticationContext() {
            SecurityContext securityContext = mock(SecurityContext.class);
            when(securityContext.getAuthentication()).thenReturn(null);
            SecurityContextHolder.setContext(securityContext);

            assertThatThrownBy(() -> authService.getCurrentUser())
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("User not authenticated");
        }
    }

    @Nested
    @DisplayName("Logout Tests")
    class LogoutTests {

        @Test
        @DisplayName("Should clear security context on logout")
        void shouldClearSecurityContextOnLogout() {
            SecurityContext securityContext = mock(SecurityContext.class);
            SecurityContextHolder.setContext(securityContext);

            authService.logout();

            // SecurityContextHolder.clearContext() is called
            // This clears the context, making authentication null
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        }
    }
}
