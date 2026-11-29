package com.example.librarymanagementsystem.repository;

import com.example.librarymanagementsystem.domain.UserRole;
import com.example.librarymanagementsystem.modal.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Set;

public interface UserRepository extends JpaRepository<User, Long> {

    User findByEmail(String email);
    Set<User> findByRole(UserRole role);
}