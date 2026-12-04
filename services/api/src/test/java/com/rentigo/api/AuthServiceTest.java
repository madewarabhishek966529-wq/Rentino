package com.rentigo.api;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AuthRequest;
import com.rentigo.api.dto.RegisterRequest;
import com.rentigo.api.entity.FailedLoginAttempt;
import com.rentigo.api.entity.TokenBlocklist;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.FailedLoginAttemptRepository;
import com.rentigo.api.repository.TokenBlocklistRepository;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import com.rentigo.api.security.JwtService;
import com.rentigo.api.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private FailedLoginAttemptRepository failedLoginAttemptRepository;
    @Mock
    private TokenBlocklistRepository tokenBlocklistRepository;
    @Mock
    private AuthenticationManager authenticationManager;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "change-me-to-a-long-random-secret-at-least-32-chars");
        ReflectionTestUtils.setField(jwtService, "accessTokenTtlMinutes", 15L);
        ReflectionTestUtils.setField(jwtService, "refreshTokenTtlDays", 7L);
        authService = new AuthService(
            userRepository, userRoleRepository,
            failedLoginAttemptRepository, tokenBlocklistRepository,
            passwordEncoder, jwtService, authenticationManager
        );
    }

    @Test
    void testRegisterNormalizesEmailAndHashesPassword() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Priya Sharma");
        req.setEmail("Priya@Example.com");
        req.setPassword("SecureP@ss1234");

        when(userRepository.existsByEmail("priya@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        authService.register(req);

        verify(userRepository).save(argThat(u ->
                u.getEmail().equals("priya@example.com") &&
                passwordEncoder.matches("SecureP@ss1234", u.getPasswordHash())
        ));
        verify(userRoleRepository).save(argThat(ur -> ur.getRole() == Role.CUSTOMER));
    }

    @Test
    void testRegisterDuplicateEmailThrows() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Dup");
        req.setEmail("dup@example.com");
        req.setPassword("SecureP@ss1234");
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
    }

    @Test
    void testRegisterWeakPasswordThrows() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Weak");
        req.setEmail("weak@example.com");
        req.setPassword("weak");
        when(userRepository.existsByEmail("weak@example.com")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void testLoginAndRefreshRejectsAccessToken() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setFullName("Customer");
        user.setEmail("customer@rentigo.com");
        user.setStatus(User.UserStatus.ACTIVE);

        when(authenticationManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken("customer@rentigo.com", "pw")
        );
        when(userRepository.findByEmail("customer@rentigo.com")).thenReturn(Optional.of(user));
        when(userRoleRepository.findRolesByUserId(userId)).thenReturn(Set.of(Role.CUSTOMER));

        AuthRequest loginReq = new AuthRequest();
        loginReq.setEmail("customer@rentigo.com");
        loginReq.setPassword("customer123");

        var auth = authService.login(loginReq, "127.0.0.1");
        assertNotNull(auth.getAccessToken());
        assertNotNull(auth.getRefreshToken());
        assertFalse(jwtService.isRefreshToken(auth.getAccessToken()));
        assertTrue(jwtService.isRefreshToken(auth.getRefreshToken()));
        assertEquals(List.of("CUSTOMER"), auth.getUser().getRoles());

        // Access token must not be accepted on refresh endpoint
        assertThrows(ApiException.class, () -> authService.refresh(auth.getAccessToken()));

        // Valid refresh token succeeds
        var refreshed = authService.refresh(auth.getRefreshToken());
        assertNotNull(refreshed.getAccessToken());
    }

    @Test
    void testJwtTokenGenerationWithRawUtf8Secret() {
        var userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("test@example.com")
                .password("password")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                .build();

        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        assertNotEquals(accessToken, refreshToken);
        assertTrue(jwtService.isTokenValid(accessToken, userDetails));
        assertTrue(jwtService.isTokenValid(refreshToken, userDetails));
        assertEquals("test@example.com", jwtService.extractUsername(accessToken));
    }
}
