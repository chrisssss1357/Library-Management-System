package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.payload.dto.PaymentDTO;
import com.example.librarymanagementsystem.payload.request.PaymentInitiateRequest;
import com.example.librarymanagementsystem.payload.request.PaymentVerifyRequest;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;
import com.example.librarymanagementsystem.payload.response.RevenueStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

    PaymentInitiateResponse initiatePayment(PaymentInitiateRequest request) throws PaymentException;

    PaymentDTO verifyPayment(PaymentVerifyRequest request) throws PaymentException;

    PaymentDTO getPaymentById(Long paymentId) throws PaymentException;

    PaymentDTO getPaymentByTransactionId(String transactionId) throws PaymentException;

    Page<PaymentDTO> getUserPayments(Long userId, Pageable pageable) throws PaymentException;

    Page<PaymentDTO> getAllPayments(Pageable pageable);

    PaymentDTO cancelPayment(Long paymentId) throws PaymentException;

    PaymentInitiateResponse retryPayment(Long paymentId) throws PaymentException;

    RevenueStatisticsResponse getMonthlyRevenue();
}