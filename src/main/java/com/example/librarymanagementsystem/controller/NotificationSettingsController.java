package com.example.librarymanagementsystem.controller;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.NotificationSettingsDTO;
import com.example.librarymanagementsystem.payload.request.UpdateNotificationSettingsRequest;
import com.example.librarymanagementsystem.payload.response.ApiResponse;
import com.example.librarymanagementsystem.service.NotificationSettingsService;
import com.example.librarymanagementsystem.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/notification-settings")
@RequiredArgsConstructor
public class NotificationSettingsController {

    private final NotificationSettingsService notificationSettingsService;
    private final UserService userService;


    @GetMapping
    public ResponseEntity<NotificationSettingsDTO> getSettings(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        NotificationSettingsDTO settings = notificationSettingsService
                .getSettings(user);

        return ResponseEntity.ok(settings);
    }


    @PutMapping
    public ResponseEntity<NotificationSettingsDTO> updateSettings(
            @RequestHeader("Authorization") String jwt,
            @Valid @RequestBody UpdateNotificationSettingsRequest request) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        NotificationSettingsDTO updatedSettings
                = notificationSettingsService.updateSettings(user, request);

        return ResponseEntity.ok(updatedSettings);
    }
}