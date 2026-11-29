package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.UserDTO;
import com.example.librarymanagementsystem.payload.response.AuthResponse;



public interface AuthService {
    AuthResponse login(String username, String password) throws UserException;
    AuthResponse signup(UserDTO req) throws UserException;

    void createPasswordResetToken(String email) throws UserException;
    void resetPassword(String token, String newPassword);
}