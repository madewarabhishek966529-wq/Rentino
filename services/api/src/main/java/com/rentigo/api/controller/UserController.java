package com.rentigo.api.controller;

import com.rentigo.api.dto.AuthResponse.UserInfo;
import com.rentigo.api.entity.User;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public UserController(UserRepository userRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<UserInfo> getMe(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<String> roles = userRoleRepository.findRolesByUserId(user.getId()).stream()
                .map(ur -> ur.getRole().name())
                .toList();

        UserInfo info = new UserInfo(
            user.getId().toString(),
            user.getFullName(),
            user.getEmail(),
            roles
        );
        return ResponseEntity.ok(info);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserInfo> getUser(@PathVariable UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<String> roles = userRoleRepository.findRolesByUserId(userId).stream()
                .map(ur -> ur.getRole().name())
                .toList();

        UserInfo info = new UserInfo(
            user.getId().toString(),
            user.getFullName(),
            user.getEmail(),
            roles
        );
        return ResponseEntity.ok(info);
    }
}