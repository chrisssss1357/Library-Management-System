package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.exception.SubscriptionException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.SubscriptionDTO;
import com.example.librarymanagementsystem.payload.request.SubscribeRequest;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;


public interface SubscriptionService {


    PaymentInitiateResponse subscribe(SubscribeRequest request) throws SubscriptionException, UserException, PaymentException;


    SubscriptionDTO getUsersActiveSubscription(Long userId) throws SubscriptionException, UserException;


    List<SubscriptionDTO> getUserSubscriptions(Long userId) throws SubscriptionException, UserException;


    PaymentInitiateResponse renewSubscription(Long subscriptionId, SubscribeRequest request) throws SubscriptionException, UserException, PaymentException;


    SubscriptionDTO cancelSubscription(Long subscriptionId, String reason) throws SubscriptionException;


    SubscriptionDTO getSubscriptionById(Long id) throws SubscriptionException;


    SubscriptionDTO activateSubscription(Long subscriptionId, Long paymentId) throws SubscriptionException;


    List<SubscriptionDTO> getAllActiveSubscriptions(Pageable pageable);


    void deactivateExpiredSubscriptions();


    boolean hasValidSubscription(Long userId);
}