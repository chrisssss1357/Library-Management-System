package com.example.librarymanagementsystem.controller;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.mapper.UserMapper;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.UserDTO;
import com.example.librarymanagementsystem.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/users") // << ruta de admin
@PreAuthorize("hasRole('ADMIN')")   // toate rutele din acest controller sunt protejate
public class AdminUserController {

    private final UserService userService;

    // =========================
    // LIST USERS
    // =========================
    @GetMapping
    public ResponseEntity<List<User>> getUsersList() {
        return ResponseEntity.ok(userService.getUsers());
    }

    // =========================
    // GET USER BY ID
    // =========================
    @GetMapping("/{userId}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long userId) throws UserException {
        User user = userService.getUserById(userId);
        return ResponseEntity.ok(UserMapper.toDTO(user));
    }

    // =========================
    // TOGGLE ACTIVE
    // =========================
    @PatchMapping("/{userId}/toggle-active")
    public ResponseEntity<UserDTO> toggleUserActive(@PathVariable Long userId) throws UserException {
        User updatedUser = userService.toggleUserActive(userId);
        return ResponseEntity.ok(UserMapper.toDTO(updatedUser));
    }

    // =========================
    // VERIFY USER
    // =========================
    @PatchMapping("/{userId}/verify")
    public ResponseEntity<UserDTO> toggleUserVerification(@PathVariable Long userId) throws UserException {
        User updatedUser = userService.toggleUserVerification(userId);
        return ResponseEntity.ok(UserMapper.toDTO(updatedUser));
    }

    // =========================
    // STATISTICS
    // =========================
    @GetMapping("/statistics")
    public ResponseEntity<UserStatisticsResponse> getUserStatistics() {
        return ResponseEntity.ok(
                new UserStatisticsResponse(userService.getTotalUserCount())
        );
    }

    public record UserStatisticsResponse(long totalUsers) {}
}