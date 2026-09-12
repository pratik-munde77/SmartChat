package com.smartchat.auth;
import com.google.firebase.auth.FirebaseAuth;

import com.smartchat.common.dto.AuthDtos;
import com.smartchat.common.dto.UserDto;
import com.smartchat.common.exception.ApiException;
import com.smartchat.security.JwtTokenProvider;
import com.smartchat.user.User;
import com.smartchat.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    private final FirebaseAuth firebaseAuth;

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = verifyFirebaseToken(request.idToken());
        
        if (userRepository.existsByUsername(email)) {
            throw new ApiException("User already exists", HttpStatus.CONFLICT);
        }
        
        User user = User.builder()
                .username(email)
                .passwordHash("FIREBASE_AUTH") // Placeholder since we use Firebase
                .displayName(request.displayName())
                .status("Hey there! I am using Smart Chat")
                .build();
        userRepository.save(user);
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = verifyFirebaseToken(request.idToken());
        
        User user = userRepository.findByUsername(email)
                .orElseThrow(() -> new ApiException("User not found. Please register first.", HttpStatus.NOT_FOUND));
                
        return buildAuthResponse(user);
    }

    private String verifyFirebaseToken(String idToken) {
        try {
            return firebaseAuth.verifyIdToken(idToken).getEmail();
        } catch (Exception e) {
            throw new ApiException("Invalid Firebase token", HttpStatus.UNAUTHORIZED);
        }
    }

    private AuthDtos.AuthResponse buildAuthResponse(User user) {
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        return new AuthDtos.AuthResponse(token, UserDto.from(user));
    }
}
