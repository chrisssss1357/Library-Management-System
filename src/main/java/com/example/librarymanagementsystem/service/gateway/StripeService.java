package com.example.librarymanagementsystem.service.gateway;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.librarymanagementsystem.domain.PaymentStatus;
import com.example.librarymanagementsystem.event.PaymentSuccessEvent;
import com.example.librarymanagementsystem.event.publisher.PaymentEventPublisher;
import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.modal.Payment;
import com.example.librarymanagementsystem.modal.Subscription;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;
import com.example.librarymanagementsystem.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class StripeService {

    @Value("${stripe.api.key:}")
    private String stripeSecretKey;

    @Value("${stripe.publishable.key:}")
    private String stripePublishableKey;

    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher paymentEventPublisher;

    public PaymentInitiateResponse createPaymentIntent(Payment payment) throws PaymentException {
        try {
            log.info("Creating Stripe PaymentIntent for payment ID: {}", payment.getId());

            String clientSecret = "pi_" + System.currentTimeMillis() + "_secret_mock";

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setCompletedAt(LocalDateTime.now());
            payment.setGatewayPaymentId(clientSecret);
            payment = paymentRepository.save(payment);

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

            PaymentInitiateResponse response = new PaymentInitiateResponse();
            response.setPaymentId(payment.getId());
            response.setGateway(payment.getGateway());

            response.setTransactionId(payment.getTransactionId());
            response.setRazorpayOrderId(null);

            response.setAmount(payment.getAmount());
            response.setCurrency(payment.getCurrency());
            response.setDescription(payment.getDescription());

            response.setCheckoutUrl(null);

            response.setSuccess(true);
            response.setMessage("Stripe PaymentIntent created successfully - Subscription will be activated");

            log.info("Stripe payment marked SUCCESS and PaymentSuccessEvent published for paymentId={}", payment.getId());
            return response;

        } catch (Exception e) {
            log.error("Error creating Stripe PaymentIntent", e);
            throw new PaymentException("Failed to create Stripe PaymentIntent: " + e.getMessage(), e);
        }
    }

    public boolean verifyPayment(String paymentIntentId) throws PaymentException {
        try {
            log.info("Verifying Stripe payment: {}", paymentIntentId);
            return true;
        } catch (Exception e) {
            log.error("Error verifying Stripe payment", e);
            throw new PaymentException("Failed to verify Stripe payment: " + e.getMessage(), e);
        }
    }

    public String getPaymentIntentStatus(String paymentIntentId) throws PaymentException {
        try {
            log.info("Retrieving Stripe PaymentIntent status: {}", paymentIntentId);
            return "succeeded";
        } catch (Exception e) {
            log.error("Error retrieving Stripe PaymentIntent status", e);
            throw new PaymentException("Failed to retrieve payment status: " + e.getMessage(), e);
        }
    }

    public String createSubscriptionPaymentLink(User user, Subscription subscription, Payment payment)
            throws PaymentException {
        try {
            log.info("Creating Stripe payment link for subscription: {}", subscription.getId());
            return "https://checkout.stripe.com/c/pay/mock_session_" + System.currentTimeMillis();
        } catch (Exception e) {
            log.error("Error creating Stripe payment link", e);
            throw new PaymentException("Failed to create Stripe payment link: " + e.getMessage(), e);
        }
    }

    public String getStripePublishableKey() {
        return stripePublishableKey;
    }

    public boolean isConfigured() {
        return stripeSecretKey != null && !stripeSecretKey.isEmpty()
                && stripePublishableKey != null && !stripePublishableKey.isEmpty();
    }
}