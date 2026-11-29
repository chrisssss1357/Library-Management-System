package com.example.librarymanagementsystem.controller;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.mapper.UserMapper;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.UserDTO;
import com.example.librarymanagementsystem.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    // =========================
    // GET PROFILE
    // =========================
    @GetMapping("/profile")
    public ResponseEntity<UserDTO> getUserProfile(
            @RequestHeader("Authorization") String jwt
    ) throws UserException {

        User user = userService.getUserFromJwtToken(jwt);
        return ResponseEntity.ok(UserMapper.toDTO(user));
    }

    // =========================
    // UPDATE PROFILE
    // =========================
    @PatchMapping("/profile")
    public ResponseEntity<UserDTO> updateUserProfile(
            @RequestHeader("Authorization") String jwt,
            @RequestBody UserDTO userDTO
    ) throws UserException {

        User updatedUser = userService.updateUserProfile(jwt, userDTO);
        return ResponseEntity.ok(UserMapper.toDTO(updatedUser));
    }

    // =========================
    // LIST USERS
    // =========================
    @GetMapping("/list")
    public ResponseEntity<List<User>> getUsersList() {
        return ResponseEntity.ok(userService.getUsers());
    }

    // =========================
    // GET USER BY ID
    // =========================
    @GetMapping("/{userId}")
    public ResponseEntity<UserDTO> getUserById(
            @PathVariable Long userId
    ) throws UserException {

        User user = userService.getUserById(userId);
        return ResponseEntity.ok(UserMapper.toDTO(user));
    }

    // =========================
    // STATISTICS (ADMIN)
    // =========================
    @GetMapping("/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserStatisticsResponse> getUserStatistics() {
        return ResponseEntity.ok(
                new UserStatisticsResponse(userService.getTotalUserCount())
        );
    }

    public record UserStatisticsResponse(long totalUsers) {}
}