package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.domain.UserRole;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.UserDTO;

import java.util.List;
import java.util.Set;

public interface UserService {

    User getUserByEmail(String email) throws UserException;

    User getUserFromJwtToken(String jwt) throws UserException;

    User getUserById(Long id) throws UserException;

    Set<User> getUserByRole(UserRole role) throws UserException;

    List<User> getUsers();

    User getCurrentUser();

    long getTotalUserCount();

    User save(User user);

    User updateUserProfile(String jwt, UserDTO userDTO) throws UserException;

    User toggleUserVerification(Long userId) throws UserException;

    User toggleUserActive(Long userId) throws UserException;
}