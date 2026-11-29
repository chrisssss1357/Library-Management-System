package com.example.librarymanagementsystem.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import com.example.librarymanagementsystem.domain.PaymentStatus;
import com.example.librarymanagementsystem.domain.PaymentType;
import com.example.librarymanagementsystem.event.PaymentSuccessEvent;
import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.exception.SubscriptionException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.mapper.SubscriptionMapper;
import com.example.librarymanagementsystem.modal.Payment;
import com.example.librarymanagementsystem.modal.Subscription;
import com.example.librarymanagementsystem.modal.SubscriptionPlan;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.SubscriptionDTO;
import com.example.librarymanagementsystem.payload.request.PaymentInitiateRequest;
import com.example.librarymanagementsystem.payload.request.SubscribeRequest;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;
import com.example.librarymanagementsystem.repository.PaymentRepository;
import com.example.librarymanagementsystem.repository.SubscriptionPlanRepository;
import com.example.librarymanagementsystem.repository.SubscriptionRepository;
import com.example.librarymanagementsystem.repository.UserRepository;
import com.example.librarymanagementsystem.service.PaymentService;
import com.example.librarymanagementsystem.service.SubscriptionService;
import com.example.librarymanagementsystem.service.UserService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;

    private final SubscriptionMapper subscriptionMapper;

    private final UserService userService;
    private final PaymentService paymentService;

    @Override
    @Transactional
    public PaymentInitiateResponse subscribe(SubscribeRequest request)
            throws SubscriptionException, UserException, PaymentException {

        log.info("Processing subscription request for user: {}, plan ID: {}",
                request.getUserId(), request.getPlanId());

        // 1) Current authenticated user
        User user = getCurrentAuthenticatedUser();

        // 2) Subscription plan
        SubscriptionPlan plan = subscriptionPlanRepository.findById(request.getPlanId())
                .orElseThrow(() -> new SubscriptionException("Subscription plan not found with ID: " + request.getPlanId()));

        if (!Boolean.TRUE.equals(plan.getIsActive())) {
            throw new SubscriptionException("Subscription plan is not currently available: " + plan.getName());
        }

        // 3) Check existing active subscription
        Optional<Subscription> existingSubscription =
                subscriptionRepository.findActiveSubscriptionByUserId(user.getId(), LocalDate.now());

        if (existingSubscription.isPresent()) {
            throw new SubscriptionException("User already has an active subscription. Please cancel it before subscribing to a new plan.");
        }

        // 4) Create subscription (inactive until payment success)
        Subscription subscription = new Subscription();
        subscription.setUser(user);
        subscription.setPlan(plan);
        subscription.setAutoRenew(request.getAutoRenew() != null ? request.getAutoRenew() : false);

        subscription.initializeFromPlan();
        subscription.setIsActive(false);

        subscription = subscriptionRepository.save(subscription);
        log.info("Subscription created with ID: {}", subscription.getId());

        // 5) Create payment through PaymentService
        PaymentInitiateRequest paymentInitiateRequest = PaymentInitiateRequest.builder()
                .userId(user.getId())
                .subscriptionId(subscription.getId())
                .paymentType(PaymentType.MEMBERSHIP)
                .gateway(request.getPaymentGateway())
                .amount(subscription.getPrice())
                .currency(subscription.getCurrency())
                .description("Library Subscription - " + plan.getName())
                .build();

        return paymentService.initiatePayment(paymentInitiateRequest);
    }

    @Override
    public SubscriptionDTO activateSubscription(Long subscriptionId, Long paymentId)
            throws SubscriptionException {

        log.info("Activating subscription: {} after payment: {}", subscriptionId, paymentId);

        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionException("Subscription not found with ID: " + subscriptionId));

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new SubscriptionException("Payment not found with ID: " + paymentId));

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new SubscriptionException("Cannot activate subscription. Payment status is: " + payment.getStatus());
        }

        if (payment.getSubscription() == null || !payment.getSubscription().getId().equals(subscriptionId)) {
            throw new SubscriptionException("Payment does not belong to this subscription");
        }

        subscription.setIsActive(true);

        // Ensure dates are valid
        if (subscription.getStartDate() == null || subscription.getStartDate().isBefore(LocalDate.now())) {
            subscription.setStartDate(LocalDate.now());
            subscription.calculateEndDate();
        }

        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription activated successfully: {}", subscriptionId);
        return subscriptionMapper.toDTO(subscription);
    }

    @Override
    public SubscriptionDTO getUsersActiveSubscription(Long userId)
            throws SubscriptionException, UserException {

        Long resolvedUserId;

        if (userId != null) {
            if (!userRepository.existsById(userId)) {
                throw new SubscriptionException("User not found with ID: " + userId);
            }
            resolvedUserId = userId;
        } else {
            User user = userService.getCurrentUser();
            resolvedUserId = user.getId();
        }

        Subscription subscription = subscriptionRepository
                .findActiveSubscriptionByUserId(resolvedUserId, LocalDate.now())
                .orElseThrow(() -> new SubscriptionException("No active subscription found for user ID: " + resolvedUserId));

        return subscriptionMapper.toDTO(subscription);
    }

    @Override
    public List<SubscriptionDTO> getUserSubscriptions(Long userId)
            throws SubscriptionException, UserException {

        if (userId != null) {
            if (!userRepository.existsById(userId)) {
                throw new SubscriptionException("User not found with ID: " + userId);
            }
        } else {
            User user = userService.getCurrentUser();
            userId = user.getId();
        }

        List<Subscription> subscriptions = subscriptionRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return subscriptions.stream().map(subscriptionMapper::toDTO).toList();
    }

    @Override
    public PaymentInitiateResponse renewSubscription(Long subscriptionId, SubscribeRequest request)
            throws SubscriptionException, UserException, PaymentException {

        log.info("Renewing subscription: {}", subscriptionId);

        Subscription oldSubscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionException("Subscription not found with ID: " + subscriptionId));

        if (Boolean.TRUE.equals(oldSubscription.getIsActive())) {
            oldSubscription.setIsActive(false);
            oldSubscription.setCancelledAt(LocalDateTime.now());
            oldSubscription.setCancellationReason("Renewed to new subscription");
            subscriptionRepository.save(oldSubscription);
        }

        request.setUserId(oldSubscription.getUser().getId());
        if (request.getPlanId() == null) {
            request.setPlanId(oldSubscription.getPlan().getId());
        }

        return subscribe(request);
    }

    @Override
    public SubscriptionDTO cancelSubscription(Long subscriptionId, String reason)
            throws SubscriptionException {

        log.info("Cancelling subscription: {} with reason: {}", subscriptionId, reason);

        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionException("Subscription not found with ID: " + subscriptionId));

        if (!Boolean.TRUE.equals(subscription.getIsActive())) {
            throw new SubscriptionException("Subscription is already inactive");
        }

        subscription.setIsActive(false);
        subscription.setCancelledAt(LocalDateTime.now());
        subscription.setCancellationReason(reason != null ? reason : "Cancelled by user");

        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription cancelled successfully: {}", subscriptionId);
        return subscriptionMapper.toDTO(subscription);
    }

    @Override
    public SubscriptionDTO getSubscriptionById(Long id) throws SubscriptionException {
        Subscription subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new SubscriptionException("Subscription not found with ID: " + id));
        return subscriptionMapper.toDTO(subscription);
    }

    @Override
    public List<SubscriptionDTO> getAllActiveSubscriptions(Pageable pageable) {
        // (Țin exact logica ta: aduce toate, chiar dacă pageable nu e folosit)
        List<Subscription> subscriptions = subscriptionRepository.findAll();
        return subscriptions.stream().map(subscriptionMapper::toDTO).toList();
    }

    @Override
    public void deactivateExpiredSubscriptions() {
        log.info("Running subscription expiry check at {}", LocalDateTime.now());

        List<Subscription> expiredSubscriptions =
                subscriptionRepository.findExpiredActiveSubscriptions(LocalDate.now());

        int deactivatedCount = 0;

        for (Subscription subscription : expiredSubscriptions) {
            subscription.setIsActive(false);
            subscription.setNotes(
                    (subscription.getNotes() != null ? subscription.getNotes() + "\n" : "")
                            + "Auto-deactivated on " + LocalDate.now() + " due to expiry"
            );
            subscriptionRepository.save(subscription);
            deactivatedCount++;

            log.debug("Deactivated expired subscription ID: {} for user: {}",
                    subscription.getId(), subscription.getUser().getEmail());
        }

        log.info("Deactivated {} expired subscriptions", deactivatedCount);
    }

    @Override
    public boolean hasValidSubscription(Long userId) {
        return subscriptionRepository.hasActiveSubscription(userId, LocalDate.now());
    }

    // ==================== EVENT LISTENER ====================

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void handlePaymentSuccess(PaymentSuccessEvent event) {
        log.info("Received PaymentSuccessEvent AFTER_COMMIT for payment ID: {}, type: {}",
                event.getPaymentId(), event.getPaymentType());

        if (event.getPaymentType() == PaymentType.MEMBERSHIP && event.getSubscriptionId() != null) {
            try {
                log.info("Activating subscription {} after payment success", event.getSubscriptionId());
                activateSubscription(event.getSubscriptionId(), event.getPaymentId());
                log.info("Subscription {} activated successfully via AFTER_COMMIT event", event.getSubscriptionId());
            } catch (SubscriptionException e) {
                log.error("Failed to activate subscription {} via AFTER_COMMIT event: {}",
                        event.getSubscriptionId(), e.getMessage(), e);
            }
        }
    }

    // ==================== HELPER ====================

    private User getCurrentAuthenticatedUser() throws UserException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserException("User not authenticated");
        }

        String email = authentication.getName();
        User user = userRepository.findByEmail(email);

        if (user == null) {
            throw new UserException("Authenticated user not found");
        }

        return user;
    }
}