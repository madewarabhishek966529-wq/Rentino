package com.rentigo.api.service;

import com.rentigo.api.dto.AuthRequest;
import com.rentigo.api.dto.AuthResponse;
import com.rentigo.api.dto.RegisterRequest;
import com.rentigo.api.entity.User;
import com.rentigo.api.entity.UserRole.Role;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import com.rentigo.api.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       UserRoleRepository userRoleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(User.UserStatus.ACTIVE);
        user = userRepository.save(user);

        UserRole customerRole = new UserRole();
        customerRole.setId(new UserRole.UserRoleId(user.getId(), Role.CUSTOMER));
        customerRole.setUser(user);
        customerRole.setRole(Role.CUSTOMER);
        userRoleRepository.save(customerRole);
    }

    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(request.getEmail())
                .password("")
                .authorities(java.util.Collections.emptyList())
                .build();

        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        // Fetch user info for response
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<String> roles = userRoleRepository.findRolesByUserId(user.getId()).stream()
                .map(ur -> ur.getRole().name())
                .collect(Collectors.toList());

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

    public AuthResponse refresh(String refreshToken) {
        String username = jwtService.extractUsername(refreshToken);
        UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(username)
                .password("")
                .authorities(java.util.Collections.emptyList())
                .build();

        if (!jwtService.isTokenValid(refreshToken, userDetails)) {
            throw new RuntimeException("Invalid refresh token");
        }

        String newAccessToken = jwtService.generateToken(userDetails);
        String newRefreshToken = jwtService.generateRefreshToken(userDetails);

        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<String> roles = userRoleRepository.findRolesByUserId(user.getId()).stream()
                .map(ur -> ur.getRole().name())
                .collect(Collectors.toList());

        return new AuthResponse(
            newAccessToken,
            newRefreshToken,
            new AuthResponse.UserInfo(
                user.getId().toString(),
                user.getFullName(),
                user.getEmail(),
                roles
            )
        );
    }
}