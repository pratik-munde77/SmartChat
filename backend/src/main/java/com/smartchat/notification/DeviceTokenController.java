package com.smartchat.notification;

import com.smartchat.common.dto.ChatDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class DeviceTokenController {

    private final DeviceTokenService deviceTokenService;

    @PostMapping("/device-token")
    public void registerDeviceToken(@Valid @RequestBody ChatDtos.RegisterDeviceTokenRequest request) {
        deviceTokenService.registerToken(request);
    }

    @DeleteMapping("/device-token")
    public void unregisterDeviceToken(@RequestParam String token) {
        deviceTokenService.unregisterToken(token);
    }
}
