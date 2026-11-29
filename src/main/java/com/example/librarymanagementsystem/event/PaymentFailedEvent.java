package com.example.librarymanagementsystem.event;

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
public class PaymentFailedEvent {


    private Long paymentId;


    private Long userId;


    private PaymentType paymentType;


    private Long amount;


    private String currency;


    private Long subscriptionId;


    private Long fineId;


    private Long bookLoanId;


    private String failureReason;


    private String gatewayPaymentId;


    private String transactionId;


    private LocalDateTime failedAt;


    private String description;


    private String userEmail;


    private String userName;
}