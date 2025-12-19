package com.example.customer_api.controller;


import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.example.customer_api.dto.ChangePasswordDTO;
import com.example.customer_api.dto.LoginRequestDTO;
import com.example.customer_api.dto.LoginResponseDTO;
import com.example.customer_api.dto.RefreshTokenDTO;
import com.example.customer_api.dto.RegisterRequestDTO;
import com.example.customer_api.dto.ResetPasswordDTO;
import com.example.customer_api.dto.UpdateProfileDTO;
import com.example.customer_api.dto.UpdateRoleDTO;
import com.example.customer_api.dto.UserResponseDTO;
import com.example.customer_api.entity.RefreshToken;
import com.example.customer_api.entity.User;
import com.example.customer_api.exception.ResourceNotFoundException;
import com.example.customer_api.repository.RefreshTokenRepository;
import com.example.customer_api.repository.UserRepository;
import com.example.customer_api.security.JwtTokenProvider;
import com.example.customer_api.service.UserService;
import com.example.customer_api.service.UserServiceImpl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {
    
    @Autowired
    private UserService userService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

     @Autowired
    private UserServiceImpl userServiceImpl;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private JwtTokenProvider tokenProvider;

    
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequest) {
        LoginResponseDTO response = userService.login(loginRequest);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody RegisterRequestDTO registerRequest) {
        UserResponseDTO response = userService.register(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        
        UserResponseDTO user = userService.getCurrentUser(username);
        return ResponseEntity.ok(user);
    }
    
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Logged out successfully. Please remove token from client.");
        return ResponseEntity.ok(response);
    }

        @PutMapping("/change-password")
        public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
            
            // 1. Get current user from SecurityContext
                String username = SecurityContextHolder.getContext().getAuthentication().getName();
                User user = userRepository.findByUsername(username)
                        .orElseThrow(() -> new ResourceNotFoundException("User not found"));

                // 2. Verify current password
                
                if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
                    return ResponseEntity.badRequest().body("Incorrect password!");
                }

                // 3. Check new password matches confirm
                if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
                    return ResponseEntity.badRequest().body("Password does not match!");
                }
                
                

                // 4. Hash and update password
                user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
                userRepository.save(user);

                // 5. Return success message
                return ResponseEntity.ok("Password changed successfully!");
    
        }

        @PostMapping("/reset-password")
        public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
            
            // 1. Find user by reset token
            User user = userRepository.findByResetToken(dto.getToken())
                    .orElseThrow(() -> new ResourceNotFoundException("Invalid or expired reset token"));

            

            // 3. Check if new password matches confirm
            if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
                return ResponseEntity.badRequest().body("Confirm password does not match");
            }

            // 4. Hash and update password
            user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
            
            // 5. Clear the reset token so it cannot be used again
            user.setResetToken(null);
            userRepository.save(user);

            return ResponseEntity.ok("Password has been reset successfully!");
        }

        @GetMapping("/profile")
    public ResponseEntity<UserResponseDTO> getProfile() {
        // 1. Get current username from SecurityContext
        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        // 2. Find user in Database
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 3. Map Entity to DTO (Return user details)
        UserResponseDTO response = userServiceImpl.convertToDTO(user);

        return ResponseEntity.ok(response);
    }

        @PutMapping("/profile")
        public ResponseEntity<UserResponseDTO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
            // 1. Get current username from SecurityContext
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            
            // 2. Find user in Database
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // 3. Update user's full name and email
            user.setFullName(dto.getFullName());
            user.setEmail(dto.getEmail());
            
            
            userRepository.save(user);

            // 4. Return updated user (Mapping to DTO using Builder)
          
            UserResponseDTO response = userServiceImpl.convertToDTO(user);
                 
            return ResponseEntity.ok(response);
        }


         @DeleteMapping("/account")
        public ResponseEntity<?> deleteAccount(@RequestParam String password) {
            // 1. Get current username from SecurityContext
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            
            // 2. Find user in Database
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // 3. Verify password before deleting
            if (!passwordEncoder.matches(password, user.getPassword())) {
                return ResponseEntity.badRequest().body("Incorrect password. Deletion failed.");
            }

            // 4. Soft delete: Set isActive = false
            user.setIsActive(false);
            userRepository.save(user);

            // 5. Return success message
            return ResponseEntity.ok("Account has been deactivated successfully.");
        }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')") // Only users with ROLE_ADMIN can access
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        // 1. Fetch all users from database
        List<User> users = userRepository.findAll();

        // 2. Map List of Entities to List of DTOs using Builder
        List<UserResponseDTO> response = users.stream()
                .map(user -> userServiceImpl.convertToDTO(user))
                .collect(Collectors.toList());

        // 3. Return the list
        return ResponseEntity.ok(response);
    }


        @PutMapping("/users/{id}/role")
        @PreAuthorize("hasRole('ADMIN')") // Only Admins can change roles
        public ResponseEntity<UserResponseDTO> updateUserRole(
                @PathVariable Long id, 
                @Valid @RequestBody UpdateRoleDTO dto) {
            
            // 1. Find the target user by ID
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User with ID " + id + " not found"));

            // 2. Update the role
            // Ensure the role string matches your security format (e.g., "ROLE_USER" or "ROLE_ADMIN")
            user.setRole(dto.getRole());
            userRepository.save(user);

            // 3. Return updated user details using Builder
            UserResponseDTO response = userServiceImpl.convertToDTO(user);

            return ResponseEntity.ok(response);
        }


        @PatchMapping("/users/{id}/status")
        @PreAuthorize("hasRole('ADMIN')") // Only Admins can toggle status
        public ResponseEntity<UserResponseDTO> toggleUserStatus(@PathVariable Long id) {
            
            // 1. Find the target user by ID
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User with ID " + id + " not found"));

            // 2. Toggle the isActive status
            // If true -> false, if false -> true
            user.setIsActive(!user.getIsActive());
            userRepository.save(user);

            // 3. Return updated user using Builder
            UserResponseDTO response = userServiceImpl.convertToDTO(user);

            return ResponseEntity.ok(response);
        }

        @PostMapping("/refresh")
        public ResponseEntity<LoginResponseDTO> refreshToken(@Valid @RequestBody RefreshTokenDTO dto) {
            
            LoginResponseDTO response = userServiceImpl.refreshAccessToken(dto);
            return ResponseEntity.ok(response);
        }


                
}
