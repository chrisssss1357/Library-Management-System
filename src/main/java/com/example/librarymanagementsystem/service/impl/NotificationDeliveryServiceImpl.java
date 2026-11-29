package com.example.librarymanagementsystem.service.impl;

import com.example.librarymanagementsystem.domain.DeliveryMethod;
import com.example.librarymanagementsystem.modal.Notification;
import com.example.librarymanagementsystem.modal.NotificationSettings;
import com.example.librarymanagementsystem.modal.PushToken;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.repository.PushTokenRepository;
import com.example.librarymanagementsystem.service.NotificationDeliveryService;
import com.example.librarymanagementsystem.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryServiceImpl implements NotificationDeliveryService {

    private final PushTokenRepository pushTokenRepository;
    private final EmailService emailService;

    @Override
    public void deliverNotification(Notification notification, NotificationSettings settings) {
        log.debug("Delivering notification {} to user {}", notification.getId(), notification.getUser().getEmail());

        log.debug("In-app notification saved for user: {}", notification.getUser().getEmail());

        if (settings.getEmailEnabled() && shouldSendEmail(notification, settings)) {
            try {
                sendEmail(notification.getUser(), notification.getTitle(), notification.getMessage());
            } catch (Exception e) {
                log.error("Failed to send email notification to user {}: {}",
                        notification.getUser().getEmail(), e.getMessage());
            }
        }

        if (settings.getPushEnabled() && shouldSendPush(notification, settings)) {
            try {
                sendPush(notification.getUser(), notification.getTitle(), notification.getMessage());
            } catch (Exception e) {
                log.error("Failed to send push notification to user {}: {}",
                        notification.getUser().getEmail(), e.getMessage());
            }
        }
    }

    @Override
    public void sendEmail(User user, String title, String message) {
        try {
            emailService.sendEmail(user.getEmail(), title, message);
        } catch (Exception e) {
            log.error("Failed to send real email to {}: {}", user.getEmail(), e.getMessage(), e);
        }
    }

    @Override
    public void sendPush(User user, String title, String message) {
        List<PushToken> activeTokens = pushTokenRepository.findByUserAndIsActiveTrue(user);

        if (activeTokens.isEmpty()) {
            log.debug("No active push tokens found for user: {}", user.getEmail());
            return;
        }

        log.info("PUSH NOTIFICATION - User: {}, Tokens: {}, Title: {}, Message: {}",
                user.getEmail(), activeTokens.size(), title, message);

        for (PushToken token : activeTokens) {
            log.debug("Would send push to token: {} ({})",
                    token.getToken().substring(0, Math.min(20, token.getToken().length())) + "...",
                    token.getPlatform());
        }
    }


    private boolean shouldSendEmail(Notification notification, NotificationSettings settings) {
        return switch (notification.getType()) {
            case DUE_DATE_ALERT -> settings.getDueDateAlertsEnabled();
            case BOOK_REMINDER -> settings.getBookRemindersEnabled();
            case NEW_ARRIVAL -> settings.getNewArrivalsEnabled();
            case RECOMMENDATION -> settings.getRecommendationsEnabled();
            case MARKETING -> settings.getMarketingEmailsEnabled();
            case RESERVATION_AVAILABLE -> settings.getReservationNotificationsEnabled();
            case SUBSCRIPTION_EXPIRING -> settings.getSubscriptionNotificationsEnabled();
            case FINE_NOTIFICATION -> true;
            case BOOK_RETURNED -> settings.getBookRemindersEnabled();
            case SYSTEM_NOTIFICATION -> true;
        };
    }


    private boolean shouldSendPush(Notification notification, NotificationSettings settings) {
        return shouldSendEmail(notification, settings);
    }
}