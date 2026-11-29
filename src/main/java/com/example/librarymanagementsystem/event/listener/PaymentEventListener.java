package com.example.librarymanagementsystem.event.listener;

import com.example.librarymanagementsystem.event.PaymentSuccessEvent;
import com.example.librarymanagementsystem.exception.SubscriptionException;
import com.example.librarymanagementsystem.service.FineService;
import com.example.librarymanagementsystem.service.SubscriptionService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventListener {

    private final FineService fineService;
    private final SubscriptionService subscriptionService;

    @Async
    @EventListener
    @Transactional
    public void handlePaymentSuccess(PaymentSuccessEvent event) throws SubscriptionException {
        log.info("Received PaymentSuccessEvent: paymentId={}, type={}, amount={}",
                event.getPaymentId(), event.getPaymentType(), event.getAmount());

        switch (event.getPaymentType()) {
            case FINE:
                fineService.markFineAsPaid(
                        event.getFineId(),
                        event.getAmount(),
                        event.getTransactionId()
                );
                break;

            case MEMBERSHIP:
                // Subscription activation handled elsewhere (ex: SubscriptionServiceImpl listener)
                break;

            default:
                log.warn("Unhandled payment type: {}", event.getPaymentType());
        }
    }
}