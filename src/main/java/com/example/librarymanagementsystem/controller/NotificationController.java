package com.example.librarymanagementsystem.controller;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.NotificationDTO;
import com.example.librarymanagementsystem.payload.request.PushTokenRequest;
import com.example.librarymanagementsystem.payload.response.ApiResponse;
import com.example.librarymanagementsystem.service.NotificationService;
import com.example.librarymanagementsystem.service.PushTokenService;
import com.example.librarymanagementsystem.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final PushTokenService pushTokenService;
    private final UserService userService;


    @GetMapping
    public ResponseEntity<Page<NotificationDTO>> getUserNotifications(
            @RequestHeader("Authorization") String jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);

        Page<NotificationDTO> notifications = notificationService
                .getUserNotifications(user, page,size);

        return ResponseEntity.ok(notifications);
    }


//    @GetMapping("/unread")
//    public ResponseEntity<Page<NotificationDTO>> getUnreadNotifications(
//            @RequestHeader("Authorization") String jwt,
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "20") int size) throws UserException {
//
//        User user = userService.getUserFromJwtToken(jwt);
//        Pageable pageable = PageRequest.of(page, size);
//        Page<NotificationDTO> notifications = notificationService.getUnreadNotifications(user, pageable);
//
//        return ResponseEntity.ok(notifications);
//    }


    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        Long count = notificationService.getUnreadCount(user);

        Map<String, Long> response = new HashMap<>();
        response.put("unreadCount", count);

        return ResponseEntity.ok(response);
    }


    @PutMapping("/{id}/read")
    public ResponseEntity<NotificationDTO> markAsRead(
            @RequestHeader("Authorization") String jwt,
            @PathVariable Long id) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        NotificationDTO notification = notificationService.markAsRead(id, user);

        return ResponseEntity.ok(notification);
    }


    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse> markAllAsRead(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        notificationService.markAllAsRead(user);

        return ResponseEntity.ok(new ApiResponse("All notifications marked as read", true));
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteNotification(
            @RequestHeader("Authorization") String jwt,
            @PathVariable Long id) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        notificationService.deleteNotification(id, user);

        return ResponseEntity.ok(new ApiResponse("Notification deleted successfully", true));
    }


    @DeleteMapping("/all")
    public ResponseEntity<ApiResponse> deleteAllNotifications(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        notificationService.deleteAllNotifications(user);

        return ResponseEntity.ok(new ApiResponse("All notifications deleted successfully", true));
    }


    @PostMapping("/push-token")
    public ResponseEntity<ApiResponse> registerPushToken(
            @RequestHeader("Authorization") String jwt,
            @Valid @RequestBody PushTokenRequest request) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        pushTokenService.registerToken(user, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Push token registered successfully", true));
    }


    @DeleteMapping("/push-token")
    public ResponseEntity<ApiResponse> deletePushToken(
            @RequestHeader("Authorization") String jwt,
            @RequestBody Map<String, String> request) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        String token = request.get("token");

        if (token == null || token.isEmpty()) {
            throw new UserException("Token is required");
        }

        pushTokenService.deleteToken(user, token);

        return ResponseEntity.ok(new ApiResponse("Push token deleted successfully", true));
    }
}