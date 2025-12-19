package com.example.customer_api.service;


import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.customer_api.dto.LoginRequestDTO;
import com.example.customer_api.dto.LoginResponseDTO;
import com.example.customer_api.dto.RefreshTokenDTO;
import com.example.customer_api.dto.RegisterRequestDTO;
import com.example.customer_api.dto.UserResponseDTO;
import com.example.customer_api.entity.RefreshToken;
import com.example.customer_api.entity.User;
import com.example.customer_api.entity.enums.Role;
import com.example.customer_api.exception.DuplicateResourceException;
import com.example.customer_api.exception.ResourceNotFoundException;
import com.example.customer_api.repository.RefreshTokenRepository;
import com.example.customer_api.repository.UserRepository;
import com.example.customer_api.security.JwtTokenProvider;

@Service
@Transactional
public class UserServiceImpl implements UserService {
    
    @Autowired
    private UserRepository userRepository;
   
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private AuthenticationManager authenticationManager;
    
    @Autowired
    private JwtTokenProvider tokenProvider;
    
    @Override
    public LoginResponseDTO login(LoginRequestDTO loginRequest) {
        // Authenticate user
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                loginRequest.getUsername(),
                loginRequest.getPassword()
            )
        );
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        //get user details

        User user = userRepository.findByUsername(loginRequest.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        // Generate JWT token
        String token = tokenProvider.generateToken(authentication);

        // 4. GENERATE & SAVE REFRESH TOKEN (Phần mới cho Task 9.2)
        RefreshToken refreshToken = RefreshToken.builder()
            .user(user)
            .token(java.util.UUID.randomUUID().toString()) // Tạo chuỗi ngẫu nhiên
            .expiryDate(java.time.LocalDateTime.now().plusDays(7)) // Hết hạn sau 7 ngày
            .build();
    
    
        refreshTokenRepository.save(refreshToken);
        
        
        
        return new LoginResponseDTO(
            token,
            refreshToken.getToken(),
            user.getUsername(),
            user.getEmail(),
            user.getRole().name()
        );
    }
    
    @Override
    public UserResponseDTO register(RegisterRequestDTO registerRequest) {
        // Check if username exists
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new DuplicateResourceException("Username already exists");
        }
        
        // Check if email exists
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }
        
        // Create new user
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setFullName(registerRequest.getFullName());
        user.setRole(Role.USER);  // Default role
        user.setIsActive(true);
        
        User savedUser = userRepository.save(user);
        
        return convertToDTO(savedUser);
    }
    
    @Override
    public UserResponseDTO getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        return convertToDTO(user);
    }
    
    public UserResponseDTO convertToDTO(User user) {
        return new UserResponseDTO(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getFullName(),
            user.getRole().name(),
            user.getIsActive(),
            user.getCreatedAt()
        );
    }

    public LoginResponseDTO refreshAccessToken(RefreshTokenDTO dto) {
           
            RefreshToken refreshToken = refreshTokenRepository.findByToken(dto.getRefreshToken())
                    .orElseThrow(() -> new RuntimeException("Refresh token is not in database!"));

           
            if (refreshToken.getExpiryDate().isBefore(LocalDateTime.now())) {
                refreshTokenRepository.delete(refreshToken); 
                throw new RuntimeException("Refresh token was expired. Please make a new signin request");
            }

           
            User user = refreshToken.getUser();

           
            
                String username = refreshToken.getUser().getUsername(); 

               
                String newAccessToken = tokenProvider.generateTokenFromUsername(username);

          
            return new LoginResponseDTO(
                    newAccessToken, 
                    refreshToken.getToken(), 
                    user.getUsername(), 
                    user.getEmail(), 
                    user.getRole().name()
            );
        }
}
