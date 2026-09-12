package com.smartchat.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, UUID> {

    Optional<DeviceToken> findByUserIdAndToken(UUID userId, String token);

    List<DeviceToken> findByUserId(UUID userId);

    List<DeviceToken> findByUser_IdIn(List<UUID> userIds);

    void deleteByToken(String token);
    void deleteByUser_IdAndToken(UUID userId, String token);
}
