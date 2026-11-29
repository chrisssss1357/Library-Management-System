package com.example.librarymanagementsystem.event;

import com.example.librarymanagementsystem.domain.PaymentGateway;
import com.example.librarymanagementsystem.domain.PaymentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentInitiatedEvent {


    private Long paymentId;


    private Long userId;


    private PaymentType paymentType;


    private PaymentGateway gateway;


    private Long amount;


    private String currency;


    private Long subscriptionId;


    private Long fineId;


    private Long bookLoanId;


    private String transactionId;


    private LocalDateTime initiatedAt;


    private String description;


    private String checkoutUrl;


    private String userEmail;


    private String userName;
}