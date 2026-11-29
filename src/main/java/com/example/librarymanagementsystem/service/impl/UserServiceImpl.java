package com.example.librarymanagementsystem.service.impl;

import com.example.librarymanagementsystem.configurations.JwtProvider;
import com.example.librarymanagementsystem.domain.UserRole;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.UserDTO;
import com.example.librarymanagementsystem.repository.UserRepository;
import com.example.librarymanagementsystem.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;

    @Override
    public User getUserByEmail(String email) throws UserException {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new UserException("User not found with email: " + email);
        }
        return user;
    }

    @Override
    public User getUserFromJwtToken(String jwt) throws UserException {
        String email = jwtProvider.getEmailFromJwtToken(jwt);
        return getUserByEmail(email);
    }

    @Override
    public User getUserById(Long id) throws UserException {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserException("User not found with id: " + id));
    }

    @Override
    public Set<User> getUserByRole(UserRole role) {
        return userRepository.findByRole(role);
    }

    @Override
    public User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new EntityNotFoundException("User not found");
        }
        return user;
    }

    @Override
    public List<User> getUsers() {
        return userRepository.findAll();
    }

    @Override
    public long getTotalUserCount() {
        return userRepository.count();
    }

    @Override
    public User save(User user) {
        return userRepository.save(user);
    }

    @Override
    public User toggleUserVerification(Long userId) throws UserException {
        User user = getUserById(userId);

        user.setVerified(!user.getVerified());
        return userRepository.save(user);
    }

    @Override
    public User toggleUserActive(Long userId) throws UserException {
        User user = getUserById(userId);
        // Toggle active/verified status
        user.setVerified(!user.getVerified());
        return userRepository.save(user);
    }

    @Override
    public User updateUserProfile(String jwt, UserDTO userDTO) throws UserException {
        // Obține user-ul curent din token
        User user = getUserFromJwtToken(jwt);

        // Actualizează câmpurile dacă sunt setate în DTO
        if (userDTO.getFullName() != null) {
            user.setFullName(userDTO.getFullName());
        }

        if (userDTO.getEmail() != null) {
            user.setEmail(userDTO.getEmail());
        }

        if (userDTO.getPhone() != null) {
            user.setPhone(userDTO.getPhone());
        }

        if (userDTO.getProfileImage() != null) {
            user.setProfileImage(userDTO.getProfileImage());
        }

        // Salvează modificările în baza de date
        return userRepository.save(user);
    }
}