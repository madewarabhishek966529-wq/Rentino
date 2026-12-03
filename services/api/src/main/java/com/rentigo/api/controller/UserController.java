package com.rentigo.api.controller;

import com.rentigo.api.common.ApiException;
import com.rentigo.api.dto.AuthResponse.UserInfo;
import com.rentigo.api.entity.User;
import com.rentigo.api.repository.UserRepository;
import com.rentigo.api.repository.UserRoleRepository;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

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
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        return ResponseEntity.ok(toUserInfo(user));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserInfo> updateMe(@AuthenticationPrincipal UserDetails userDetails,
                                             @RequestBody UpdateProfileRequest request) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        user = userRepository.save(user);
        return ResponseEntity.ok(toUserInfo(user));
    }

    public record UpdateProfileRequest(@Size(max = 160) String fullName, @Size(max = 32) String phone) {}

    private UserInfo toUserInfo(User user) {
        List<String> roles = userRoleRepository.findRolesByUserId(user.getId()).stream()
                .map(Enum::name)
                .sorted()
                .toList();
        return new UserInfo(user.getId().toString(), user.getFullName(), user.getEmail(), roles);
    }
}
