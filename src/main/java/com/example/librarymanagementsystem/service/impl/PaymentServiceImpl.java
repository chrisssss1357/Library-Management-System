package com.example.librarymanagementsystem.service.impl;

import com.example.librarymanagementsystem.domain.PaymentGateway;
import com.example.librarymanagementsystem.domain.PaymentStatus;
import com.example.librarymanagementsystem.event.PaymentFailedEvent;
import com.example.librarymanagementsystem.event.PaymentInitiatedEvent;
import com.example.librarymanagementsystem.event.PaymentSuccessEvent;
import com.example.librarymanagementsystem.event.publisher.PaymentEventPublisher;
import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.mapper.PaymentMapper;
import com.example.librarymanagementsystem.modal.*;
import com.example.librarymanagementsystem.payload.dto.PaymentDTO;
import com.example.librarymanagementsystem.payload.request.PaymentInitiateRequest;
import com.example.librarymanagementsystem.payload.request.PaymentVerifyRequest;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;
import com.example.librarymanagementsystem.payload.response.RevenueStatisticsResponse;
import com.example.librarymanagementsystem.payload.response.PaymentLinkResponse;
import com.example.librarymanagementsystem.repository.*;
import com.example.librarymanagementsystem.service.PaymentService;
import com.example.librarymanagementsystem.service.gateway.RazorpayService;
import com.example.librarymanagementsystem.service.gateway.StripeService;
import com.example.librarymanagementsystem.domain.FineStatus;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final BookLoanRepository bookLoanRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentMapper paymentMapper;
    private final RazorpayService razorpayService;
    private final StripeService stripeService;
    private final FineRepository fineRepository;
    private final PaymentEventPublisher paymentEventPublisher;
    @Value("${payment.mock.enabled:false}")
    private boolean mockPayments;

    @Override
    public PaymentInitiateResponse initiatePayment(PaymentInitiateRequest request) throws PaymentException {
        log.info("Initiating payment for user: {}, type: {}, gateway: {}",
                request.getUserId(), request.getPaymentType(), request.getGateway());

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new PaymentException("User not found with ID: " + request.getUserId()));

        Payment payment = new Payment();
        payment.setUser(user);
        payment.setPaymentType(request.getPaymentType());
        payment.setGateway(request.getGateway());
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency() != null ? request.getCurrency() : "RON");
        payment.setDescription(request.getDescription());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setTransactionId("TXN_" + UUID.randomUUID());
        payment.setInitiatedAt(LocalDateTime.now());

        if (request.getSubscriptionId() != null) {
            Subscription sub = subscriptionRepository.findById(request.getSubscriptionId())
                    .orElseThrow(() -> new PaymentException("Subscription not found"));
            payment.setSubscription(sub);
        }

        if (request.getBookLoanId() != null) {
            BookLoan loan = bookLoanRepository.findById(request.getBookLoanId())
                    .orElseThrow(() -> new PaymentException("Book loan not found"));
            payment.setBookLoan(loan);
        }

        if (request.getFineId() != null) {
            Fine fine = fineRepository.findById(request.getFineId())
                    .orElseThrow(() -> new PaymentException("Fine not found"));
            payment.setFine(fine);
        }

        payment = paymentRepository.save(payment);

        if (mockPayments) {
            log.warn("MOCK PAYMENT ENABLED - auto completing payment {}", payment.getId());

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setCompletedAt(LocalDateTime.now());
            payment.setGatewayPaymentId("" + UUID.randomUUID());

            payment = paymentRepository.save(payment);

            if (payment.getFine() != null) {
                Fine fine = payment.getFine();

                long outstanding = fine.getAmountOutstanding();
                if (outstanding > 0) {
                    fine.setAmountPaid(fine.getAmountPaid() + outstanding);
                }

                if (fine.getAmountOutstanding() <= 0) {
                    fine.setStatus(FineStatus.PAID);
                } else {
                    fine.setStatus(FineStatus.PARTIALLY_PAID);
                }

                fineRepository.save(fine);

                BookLoan loan = fine.getBookLoan();
                if (loan != null) {
                    bookLoanRepository.save(loan);
                }
            }

            publishPaymentSuccessEvent(payment);

            return PaymentInitiateResponse.builder()
                    .paymentId(payment.getId())
                    .gateway(payment.getGateway())
                    .transactionId(payment.getTransactionId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .description(payment.getDescription())
                    .checkoutUrl("")
                    .success(true)
                    .message("Payment completed successfully")
                    .build();
        }

        PaymentInitiateResponse response;

        if (request.getGateway() == PaymentGateway.RAZORPAY) {

            PaymentLinkResponse linkResponse = razorpayService.createPaymentLink(user, payment);

            response = PaymentInitiateResponse.builder()
                    .paymentId(payment.getId())
                    .gateway(payment.getGateway())
                    .checkoutUrl(linkResponse.getPayment_link_url())
                    .transactionId(linkResponse.getPayment_link_id())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .description(payment.getDescription())
                    .success(true)
                    .message("Payment initiated successfully")
                    .build();

            payment.setGatewayOrderId(linkResponse.getPayment_link_id());

            payment.setStatus(PaymentStatus.PROCESSING);
            payment = paymentRepository.save(payment);

            publishPaymentInitiatedEvent(payment, response.getCheckoutUrl());
            return response;

        } else if (request.getGateway() == PaymentGateway.STRIPE) {

            response = stripeService.createPaymentIntent(payment);

            payment = paymentRepository.findById(payment.getId()).orElse(payment);

            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.PROCESSING);
                payment = paymentRepository.save(payment);
            }

            publishPaymentInitiatedEvent(payment, response.getCheckoutUrl());
            return response;

        } else {
            throw new PaymentException("Unsupported payment gateway: " + request.getGateway());
        }
    }

    @Override
    public PaymentDTO verifyPayment(PaymentVerifyRequest request) throws PaymentException {
        JSONObject paymentDetails = razorpayService.fetchPaymentDetails(request.getRazorpayPaymentId());
        System.out.println("gateway payment details: " + paymentDetails);

        JSONObject notes = paymentDetails.getJSONObject("notes");
        Long paymentId = Long.parseLong(notes.optString("payment_id"));

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentException("Payment not found with ID: " + paymentId));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.warn("Payment already completed: {}", payment.getId());
            return paymentMapper.toDTO(payment);
        }

        boolean isValid = razorpayService.isValidPayment(request.getRazorpayPaymentId());

        if (payment.getGateway() == PaymentGateway.RAZORPAY) {
            if (isValid) {
                payment.setGatewayPaymentId(request.getRazorpayPaymentId());
                payment.setGatewayOrderId(request.getRazorpayOrderId());
                payment.setGatewaySignature(request.getRazorpaySignature());
            }
        } else if (payment.getGateway() == PaymentGateway.STRIPE) {
            isValid = stripeService.verifyPayment(request.getStripePaymentIntentId());
            if (isValid) {
                payment.setGatewayPaymentId(request.getStripePaymentIntentId());
            }
        }

        if (isValid) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setCompletedAt(LocalDateTime.now());
            payment = paymentRepository.save(payment);
            publishPaymentSuccessEvent(payment);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment verification failed");
            payment = paymentRepository.save(payment);
            publishPaymentFailedEvent(payment);
        }

        return paymentMapper.toDTO(payment);
    }

    @Override
    public PaymentDTO getPaymentById(Long paymentId) throws PaymentException {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentException("Payment not found with ID: " + paymentId));
        return paymentMapper.toDTO(payment);
    }

    @Override
    public PaymentDTO getPaymentByTransactionId(String transactionId) throws PaymentException {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new PaymentException("Payment not found with transaction ID: " + transactionId));
        return paymentMapper.toDTO(payment);
    }

    @Override
    public Page<PaymentDTO> getUserPayments(Long userId, Pageable pageable) throws PaymentException {
        if (!userRepository.existsById(userId)) {
            throw new PaymentException("User not found with ID: " + userId);
        }
        Page<Payment> payments = paymentRepository.findByUserIdAndActiveTrue(userId, pageable);
        return payments.map(paymentMapper::toDTO);
    }

    @Override
    public Page<PaymentDTO> getAllPayments(Pageable pageable) {
        Page<Payment> payments = paymentRepository.findAll(pageable);
        return payments.map(paymentMapper::toDTO);
    }

    @Override
    public PaymentDTO cancelPayment(Long paymentId) throws PaymentException {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentException("Payment not found with ID: " + paymentId));

        if (!payment.isPending()) {
            throw new PaymentException("Only pending payments can be cancelled");
        }

        payment.setStatus(PaymentStatus.CANCELLED);
        payment = paymentRepository.save(payment);

        log.info("Payment cancelled: {}", paymentId);
        return paymentMapper.toDTO(payment);
    }

    @Override
    public PaymentInitiateResponse retryPayment(Long paymentId) throws PaymentException {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentException("Payment not found with ID: " + paymentId));

        if (!payment.canRetry()) {
            throw new PaymentException("Payment cannot be retried. Max retry attempts reached or payment is not in failed/cancelled state");
        }

        PaymentInitiateRequest request = new PaymentInitiateRequest();
        request.setUserId(payment.getUser().getId());
        request.setBookLoanId(payment.getBookLoan() != null ? payment.getBookLoan().getId() : null);
        request.setPaymentType(payment.getPaymentType());
        request.setGateway(payment.getGateway());
        request.setAmount(payment.getAmount());
        request.setCurrency(payment.getCurrency());
        request.setDescription(payment.getDescription());

        payment.setRetryCount(payment.getRetryCount() + 1);
        paymentRepository.save(payment);

        return initiatePayment(request);
    }

    @Override
    public RevenueStatisticsResponse getMonthlyRevenue() {
        List<Payment> payments = paymentRepository.findAll();

        int currentYear = LocalDateTime.now().getYear();
        int currentMonth = LocalDateTime.now().getMonthValue();

        double totalRevenue = payments.stream()
                .filter(Payment::isSuccessful)
                .filter(p -> p.getCreatedAt() != null &&
                        p.getCreatedAt().getYear() == currentYear &&
                        p.getCreatedAt().getMonthValue() == currentMonth)
                .mapToDouble(p -> p.getAmount().doubleValue())
                .sum();

        String currency = payments.stream()
                .filter(Payment::isSuccessful)
                .map(Payment::getCurrency)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("RON");

        RevenueStatisticsResponse response = new RevenueStatisticsResponse();
        response.setMonthlyRevenue(totalRevenue);
        response.setCurrency(currency);
        response.setYear(currentYear);
        response.setMonth(currentMonth);
        return response;
    }

    private void publishPaymentInitiatedEvent(Payment payment, String checkoutUrl) {
        PaymentInitiatedEvent event = PaymentInitiatedEvent.builder()
                .paymentId(payment.getId())
                .userId(payment.getUser().getId())
                .paymentType(payment.getPaymentType())
                .gateway(payment.getGateway())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .subscriptionId(payment.getSubscription() != null ? payment.getSubscription().getId() : null)
                .fineId(payment.getFine() != null ? payment.getFine().getId() : null)
                .bookLoanId(payment.getBookLoan() != null ? payment.getBookLoan().getId() : null)
                .transactionId(payment.getTransactionId())
                .initiatedAt(payment.getInitiatedAt())
                .description(payment.getDescription())
                .checkoutUrl(checkoutUrl)
                .userEmail(payment.getUser().getEmail())
                .userName(payment.getUser().getFullName())
                .build();

        paymentEventPublisher.publishPaymentInitiated(event);
    }

    private void publishPaymentSuccessEvent(Payment payment) {
        PaymentSuccessEvent event = PaymentSuccessEvent.builder()
                .paymentId(payment.getId())
                .userId(payment.getUser().getId())
                .paymentType(payment.getPaymentType())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .subscriptionId(payment.getSubscription() != null ? payment.getSubscription().getId() : null)
                .fineId(payment.getFine() != null ? payment.getFine().getId() : null)
                .bookLoanId(payment.getBookLoan() != null ? payment.getBookLoan().getId() : null)
                .gatewayPaymentId(payment.getGatewayPaymentId())
                .transactionId(payment.getTransactionId())
                .completedAt(payment.getCompletedAt())
                .description(payment.getDescription())
                .build();

        paymentEventPublisher.publishPaymentSuccess(event);
    }

    private void publishPaymentFailedEvent(Payment payment) {
        PaymentFailedEvent event = PaymentFailedEvent.builder()
                .paymentId(payment.getId())
                .userId(payment.getUser().getId())
                .paymentType(payment.getPaymentType())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .subscriptionId(payment.getSubscription() != null ? payment.getSubscription().getId() : null)
                .fineId(payment.getFine() != null ? payment.getFine().getId() : null)
                .bookLoanId(payment.getBookLoan() != null ? payment.getBookLoan().getId() : null)
                .failureReason(payment.getFailureReason())
                .gatewayPaymentId(payment.getGatewayPaymentId())
                .transactionId(payment.getTransactionId())
                .failedAt(LocalDateTime.now())
                .description(payment.getDescription())
                .userEmail(payment.getUser().getEmail())
                .userName(payment.getUser().getFullName())
                .build();

        paymentEventPublisher.publishPaymentFailed(event);
    }
}