package com.smartchat.notification;

import com.smartchat.common.dto.ChatDtos;
import com.smartchat.security.SecurityUtils;
import com.smartchat.user.User;
import com.smartchat.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private final DeviceTokenRepository deviceTokenRepository;
    private final UserRepository userRepository;

    @Transactional
    public void registerToken(ChatDtos.RegisterDeviceTokenRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        User user = userRepository.findById(userId).orElseThrow();

        deviceTokenRepository.findByUserIdAndToken(userId, request.token())
                .ifPresentOrElse(
                        existing -> {
                            existing.setPlatform(request.platform() != null ? request.platform() : "ANDROID");
                            deviceTokenRepository.save(existing);
                        },
                        () -> deviceTokenRepository.save(DeviceToken.builder()
                                .user(user)
                                .token(request.token())
                                .platform(request.platform() != null ? request.platform() : "ANDROID")
                                .build())
                );
    }

    @Transactional
    public void unregisterToken(String token) {
        deviceTokenRepository.deleteByUser_IdAndToken(SecurityUtils.currentUserId(), token);
    }
}
