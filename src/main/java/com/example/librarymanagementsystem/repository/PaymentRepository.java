package com.example.librarymanagementsystem.repository;

import com.example.librarymanagementsystem.domain.PaymentGateway;
import com.example.librarymanagementsystem.domain.PaymentStatus;
import com.example.librarymanagementsystem.domain.PaymentType;
import com.example.librarymanagementsystem.modal.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {


    Optional<Payment> findByTransactionId(String transactionId);


    Page<Payment> findByUserIdAndActiveTrue(Long userId, Pageable pageable);
}