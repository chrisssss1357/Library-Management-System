package com.example.librarymanagementsystem.payload.dto;

import com.example.librarymanagementsystem.domain.UserRole;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class UserDTO {
    private Long id;
    private String email;
    private String password;
    private String phone;
    private String fullName;
    private String profileImage;
    private UserRole role;
    private String username;
    private LocalDateTime lastLogin;
}