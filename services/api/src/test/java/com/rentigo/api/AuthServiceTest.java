package com.rentigo.api;

import com.rentigo.api.dto.AuthRequest;
import com.rentigo.api.dto.RegisterRequest;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import com.rentigo.api.security.JwtService;
import com.rentigo.api.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Test
    void testRegisterAndLogin() {
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setFullName("Test User");
        registerRequest.setEmail("test@example.com");
        registerRequest.setPassword("password123");

        // Register should succeed
        assertDoesNotThrow(() -> authService.register(registerRequest));

        // Duplicate email should fail
        assertThrows(IllegalArgumentException.class, () -> authService.register(registerRequest));

        // User should exist
        assertTrue(userRepository.existsByEmail("test@example.com"));

        // User should have CUSTOMER role
        var user = userRepository.findByEmail("test@example.com").orElseThrow();
        var roles = userRoleRepository.findRolesByUserId(user.getId());
        assertTrue(roles.stream().anyMatch(r -> r.getRole() == Role.CUSTOMER));

        // Password should be encoded
        assertNotEquals("password123", user.getPasswordHash());
        assertTrue(passwordEncoder.matches("password123", user.getPasswordHash()));

        // Login should succeed
        AuthRequest loginRequest = new AuthRequest();
        loginRequest.setEmail("test@example.com");
        loginRequest.setPassword("password123");
        var response = authService.login(loginRequest);
        assertNotNull(response.getAccessToken());
        assertNotNull(response.getRefreshToken());
        assertNotNull(response.getUser());
        assertEquals("test@example.com", response.getUser().getEmail());

        // Wrong password should fail
        AuthRequest wrongLogin = new AuthRequest();
        wrongLogin.setEmail("test@example.com");
        wrongLogin.setPassword("wrongpassword");
        assertThrows(Exception.class, () -> authService.login(wrongLogin));
    }

    @Test
    void testJwtTokenGeneration() {
        var userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("test@example.com")
                .password("password")
                .authorities(java.util.Collections.singletonList(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CUSTOMER")
                ))
                .build();

        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        assertNotNull(accessToken);
        assertNotNull(refreshToken);
        assertFalse(accessToken.equals(refreshToken));

        assertTrue(jwtService.isTokenValid(accessToken, userDetails));
        assertTrue(jwtService.isTokenValid(refreshToken, userDetails));
        assertEquals("test@example.com", jwtService.extractUsername(accessToken));
    }
}