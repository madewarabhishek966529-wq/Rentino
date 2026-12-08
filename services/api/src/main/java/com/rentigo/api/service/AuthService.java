package com.rentigo.api.service;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AuthRequest;
import com.rentigo.api.dto.AuthResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_MINUTES = 15;

    // Password must have: 8+ chars, 1 uppercase, 1 lowercase, 1 digit, 1 special char
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^a-zA-Z\\d]).{8,}$");

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final FailedLoginAttemptRepository failedLoginAttemptRepository;
    private final TokenBlocklistRepository tokenBlocklistRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            FailedLoginAttemptRepository failedLoginAttemptRepository,
            TokenBlocklistRepository tokenBlocklistRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.failedLoginAttemptRepository = failedLoginAttemptRepository;
        this.tokenBlocklistRepository = tokenBlocklistRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email already registered");
        }

        if (!PASSWORD_PATTERN.matcher(request.getPassword()).matches()) {
            throw new IllegalArgumentException(
                "Password must be at least 8 characters with uppercase, lowercase, digit, and special character");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(User.UserStatus.ACTIVE);
        user = userRepository.save(user);

        UserRole customerRole = new UserRole();
        customerRole.setId(new UserRole.UserRoleId(user.getId(), Role.CUSTOMER));
        customerRole.setUser(user);
        customerRole.setRole(Role.CUSTOMER);
        userRoleRepository.save(customerRole);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse login(AuthRequest request, String ipAddress) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        // Check account lockout
        Instant lockoutStart = Instant.now().minus(LOCKOUT_DURATION_MINUTES, ChronoUnit.MINUTES);
        long failedCount = failedLoginAttemptRepository.countByEmailAndAttemptAtAfter(normalizedEmail, lockoutStart);
        if (failedCount >= MAX_FAILED_ATTEMPTS) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED",
                "Account is temporarily locked due to multiple failed login attempts. Try again in 15 minutes.");
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
            );
        } catch (BadCredentialsException ex) {
            recordFailedAttempt(normalizedEmail, ipAddress);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        } catch (AuthenticationServiceException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }

        // Clear failed attempts on successful login
        failedLoginAttemptRepository.deleteByEmail(normalizedEmail);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User not found"));

        return issueTokensForUser(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank() || !jwtService.isRefreshToken(refreshToken)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
        }

        // Reject already-revoked refresh tokens before rotating
        String oldJti = jwtService.extractJti(refreshToken);
        if (oldJti != null) {
            if (tokenBlocklistRepository.findByJti(oldJti).isPresent()) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED", "Refresh token has already been used or revoked");
            }
            blocklistToken(oldJti, jwtService.extractExpiration(refreshToken));
        }

        String username = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User not found"));

        if (user.getStatus() != User.UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_SUSPENDED", "Account is not active");
        }

        UserDetails userDetails = buildUserDetails(user, userRoleRepository.findRolesByUserId(user.getId()));
        if (!jwtService.isTokenValid(refreshToken, userDetails)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token expired");
        }

        return issueTokensForUser(user);
    }

    private AuthResponse issueTokensForUser(User user) {
        Set<Role> roleSet = userRoleRepository.findRolesByUserId(user.getId());
        UserDetails userDetails = buildUserDetails(user, roleSet);
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        List<String> roles = roleSet.stream().map(Enum::name).sorted().toList();
        return new AuthResponse(
            accessToken,
            refreshToken,
            new AuthResponse.UserInfo(
                user.getId().toString(),
                user.getFullName(),
                user.getEmail(),
                roles
            )
        );
    }

    private UserDetails buildUserDetails(User user, Set<Role> roles) {
        List<SimpleGrantedAuthority> authorities = roles.stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
                .toList();
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password("")
                .authorities(authorities)
                .build();
    }

    @Transactional
    public void logout(String accessToken) {
        if (accessToken != null) {
            try {
                String jti = jwtService.extractJti(accessToken);
                if (jti != null) {
                    blocklistToken(jti, jwtService.extractExpiration(accessToken));
                }
            } catch (Exception ignored) {
                // Token may be malformed; best effort blocklist
            }
        }
    }

    private void recordFailedAttempt(String email, String ipAddress) {
        FailedLoginAttempt attempt = new FailedLoginAttempt();
        attempt.setEmail(email);
        attempt.setIpAddress(ipAddress);
        failedLoginAttemptRepository.save(attempt);
    }

    private void blocklistToken(String jti, java.util.Date expiresAt) {
        TokenBlocklist blocked = new TokenBlocklist();
        blocked.setJti(jti);
        blocked.setExpiresAt(expiresAt.toInstant());
        tokenBlocklistRepository.save(blocked);
    }
}
