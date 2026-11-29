package com.example.librarymanagementsystem.service.impl;

import com.example.librarymanagementsystem.domain.BookLoanStatus;
import com.example.librarymanagementsystem.domain.NotificationType;
import com.example.librarymanagementsystem.domain.PaymentType;
import com.example.librarymanagementsystem.event.PaymentFailedEvent;
import com.example.librarymanagementsystem.event.PaymentInitiatedEvent;
import com.example.librarymanagementsystem.event.PaymentSuccessEvent;
import com.example.librarymanagementsystem.exception.BookLoanException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.mapper.NotificationMapper;
import com.example.librarymanagementsystem.modal.BookLoan;
import com.example.librarymanagementsystem.modal.Notification;
import com.example.librarymanagementsystem.modal.NotificationSettings;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.NotificationDTO;
import com.example.librarymanagementsystem.repository.BookLoanRepository;
import com.example.librarymanagementsystem.repository.NotificationRepository;
import com.example.librarymanagementsystem.service.EmailService;
import com.example.librarymanagementsystem.service.NotificationDeliveryService;
import com.example.librarymanagementsystem.service.NotificationService;
import com.example.librarymanagementsystem.service.NotificationSettingsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;


@Service
@Transactional
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final int BATCH_SIZE = 50;

    private final BookLoanRepository bookLoanRepository;
    private final EmailService emailService;
    private final NotificationRepository notificationRepository;
    private final NotificationSettingsService notificationSettingsService;
    private final NotificationDeliveryService notificationDeliveryService;

    public NotificationServiceImpl(BookLoanRepository bookLoanRepository,
                                   EmailService emailService,
                                   NotificationRepository notificationRepository,
                                   NotificationSettingsService notificationSettingsService,
                                   NotificationDeliveryService notificationDeliveryService) {
        this.bookLoanRepository = bookLoanRepository;
        this.emailService = emailService;
        this.notificationRepository = notificationRepository;
        this.notificationSettingsService = notificationSettingsService;
        this.notificationDeliveryService = notificationDeliveryService;
    }

    // ==================== BOOK LOAN NOTIFICATION METHODS ====================

    @Override
    @Transactional(readOnly = true)
    public int sendOverdueNotifications() {
        log.info("Starting to send overdue notifications");
        int notificationsSent = 0;
        int pageNumber = 0;

        try {
            Page<BookLoan> bookLoanPage;
            do {
                Pageable pageable = PageRequest.of(pageNumber, BATCH_SIZE);
                bookLoanPage = bookLoanRepository.findOverdueBookLoans(LocalDate.now(), pageable);

                for (BookLoan bookLoan : bookLoanPage.getContent()) {
                    try {
                        sendOverdueNotificationInternal(bookLoan);
                        notificationsSent++;
                    } catch (Exception e) {
                        log.error("Failed to send overdue notification for book loan ID: {}", bookLoan.getId(), e);
                    }
                }

                pageNumber++;
            } while (bookLoanPage.hasNext());

            log.info("Successfully sent {} overdue notification(s)", notificationsSent);
        } catch (Exception e) {
            log.error("Error occurred while sending overdue notifications", e);
        }

        return notificationsSent;
    }

    @Override
    @Transactional(readOnly = true)
    public int sendDueDateReminders(int daysBeforeDue) {
        log.info("Starting to send due date reminders for books due in {} days", daysBeforeDue);
        int notificationsSent = 0;
        int pageNumber = 0;

        try {
            LocalDate targetDate = LocalDate.now().plusDays(daysBeforeDue);
            Page<BookLoan> bookLoanPage;

            do {
                Pageable pageable = PageRequest.of(pageNumber, BATCH_SIZE);
                bookLoanPage = bookLoanRepository.findBookLoansByDueDateAndStatus(
                        targetDate, BookLoanStatus.CHECKED_OUT, pageable
                );

                for (BookLoan bookLoan : bookLoanPage.getContent()) {
                    try {
                        sendDueDateReminderInternal(bookLoan);
                        notificationsSent++;
                    } catch (Exception e) {
                        log.error("Failed to send due date reminder for book loan ID: {}", bookLoan.getId(), e);
                    }
                }

                pageNumber++;
            } while (bookLoanPage.hasNext());

            log.info("Successfully sent {} due date reminder(s)", notificationsSent);
        } catch (Exception e) {
            log.error("Error occurred while sending due date reminders", e);
        }

        return notificationsSent;
    }

    @Override
    @Transactional(readOnly = true)
    public void sendOverdueNotification(Long bookLoanId) {
        BookLoan bookLoan = bookLoanRepository.findById(bookLoanId)
                .orElseThrow(() -> new BookLoanException("Book loan not found with ID: " + bookLoanId));

        if (bookLoan.getIsOverdue()) {
            sendOverdueNotificationInternal(bookLoan);
        } else {
            log.warn("Book loan ID {} is not overdue. Notification not sent.", bookLoanId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void sendDueDateReminder(Long bookLoanId) {
        BookLoan bookLoan = bookLoanRepository.findById(bookLoanId)
                .orElseThrow(() -> new BookLoanException("Book loan not found with ID: " + bookLoanId));

        if (bookLoan.getStatus() == BookLoanStatus.CHECKED_OUT && !bookLoan.getIsOverdue()) {
            sendDueDateReminderInternal(bookLoan);
        } else {
            log.warn("Book loan ID {} is not eligible for due date reminder. Current status: {}",
                    bookLoanId, bookLoan.getStatus());
        }
    }

//    @Override
//    public Page<NotificationDTO> getUserNotifications(User user, Pageable pageable) {
//        return null;
//    }

//    @Override
//    public Page<NotificationDTO> getUnreadNotifications(User user, Pageable pageable) {
//        return null;
//    }

    // ==================== USER NOTIFICATION METHODS ====================


    @Override
    public Page<NotificationDTO> getUserNotifications(User user, int page, int size) {
        log.debug("Fetching notifications for user: {}, page: {}, size: {}", user.getEmail(), page, size);
        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notifications =
                notificationRepository
                        .findByUserOrderByCreatedAtDesc(user, pageable);
        return notifications.map(NotificationMapper::toDTO);
    }


    public Page<Notification> getUnreadNotifications(User user, int page, int size) {
        log.debug("Fetching unread notifications for user: {}, page: {}, size: {}", user.getEmail(), page, size);
        Pageable pageable = PageRequest.of(page, size);
        return notificationRepository.findByUserAndIsReadFalseOrderByCreatedAtDesc(user, pageable);
    }


    public Long getUnreadCount(User user) {
        log.debug("Fetching unread count for user: {}", user.getEmail());
        return notificationRepository.countByUserAndIsReadFalse(user);
    }

    @Override
    public NotificationDTO markAsRead(Long notificationId, User user) throws UserException {
        return null;
    }


    public Notification createNotification(User user, String title, String message,
                                           NotificationType type, Long relatedEntityId) {
        log.info("Creating notification for user: {}, type: {}", user.getEmail(), type);

        // Get or create user's notification settings
        NotificationSettings settings = notificationSettingsService.getOrCreateSettings(user);

        // Check if this type of notification is enabled
        if (!isNotificationTypeEnabled(type, settings)) {
            log.debug("Notification type {} is disabled for user: {}", type, user.getEmail());
            return null;
        }

        // Create and save the notification
        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .type(type)
                .relatedEntityId(relatedEntityId)
                .isRead(false)
                .build();

        Notification savedNotification = notificationRepository.save(notification);
        log.info("Successfully created notification {} for user: {}", savedNotification.getId(), user.getEmail());

        // Trigger delivery through various channels
        try {
            notificationDeliveryService.deliverNotification(savedNotification, settings);
        } catch (Exception e) {
            log.error("Failed to deliver notification {}: {}", savedNotification.getId(), e.getMessage(), e);
        }

        return savedNotification;
    }


    public Notification markAsRead(User user, Long notificationId) throws UserException {
        log.info("Marking notification {} as read for user: {}", notificationId, user.getEmail());

        Notification notification = notificationRepository.findByIdAndUser(notificationId, user)
                .orElseThrow(() -> new UserException("Notification not found or doesn't belong to user"));

        if (!notification.getIsRead()) {
            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
            log.info("Successfully marked notification {} as read", notificationId);
        } else {
            log.debug("Notification {} was already marked as read", notificationId);
        }

        return notification;
    }


    public void markAllAsRead(User user) {
        log.info("Marking all notifications as read for user: {}", user.getEmail());
        notificationRepository.markAllAsReadByUser(user);
        log.info("Successfully marked all notifications as read for user: {}", user.getEmail());
    }

    @Override
    public void deleteNotification(Long notificationId, User user) throws UserException {

    }


    public void deleteNotification(User user, Long notificationId) throws UserException {
        log.info("Deleting notification {} for user: {}", notificationId, user.getEmail());

        Notification notification = notificationRepository.findByIdAndUser(notificationId, user)
                .orElseThrow(() -> new UserException("Notification not found or doesn't belong to user"));

        notificationRepository.delete(notification);
        log.info("Successfully deleted notification {}", notificationId);
    }


    public void deleteAllNotifications(User user) {
        log.info("Deleting all notifications for user: {}", user.getEmail());
        notificationRepository.deleteAllByUser(user);
        log.info("Successfully deleted all notifications for user: {}", user.getEmail());
    }


    public Notification getNotificationById(User user, Long notificationId) throws UserException {
        log.debug("Fetching notification {} for user: {}", notificationId, user.getEmail());
        return notificationRepository.findByIdAndUser(notificationId, user)
                .orElseThrow(() -> new UserException("Notification not found or doesn't belong to user"));
    }

    // ==================== HELPER METHODS ====================


    private boolean isNotificationTypeEnabled(NotificationType type, NotificationSettings settings) {
        return switch (type) {
            case DUE_DATE_ALERT -> settings.getDueDateAlertsEnabled();
            case BOOK_REMINDER -> settings.getBookRemindersEnabled();
            case NEW_ARRIVAL -> settings.getNewArrivalsEnabled();
            case RECOMMENDATION -> settings.getRecommendationsEnabled();
            case MARKETING -> settings.getMarketingEmailsEnabled();
            case RESERVATION_AVAILABLE -> settings.getReservationNotificationsEnabled();
            case SUBSCRIPTION_EXPIRING -> settings.getSubscriptionNotificationsEnabled();
            case FINE_NOTIFICATION -> true; // Always enabled for important notifications
            case BOOK_RETURNED -> settings.getBookRemindersEnabled();
            case SYSTEM_NOTIFICATION -> true; // Always enabled for system notifications
        };
    }

    private void sendOverdueNotificationInternal(BookLoan bookLoan) {
        String userEmail = bookLoan.getUser().getEmail();
        String userName = bookLoan.getUser().getFullName();
        String bookTitle = bookLoan.getBook().getTitle();
        String dueDate = bookLoan.getDueDate().format(DATE_FORMATTER);
        int overdueDays = bookLoan.getOverdueDays();
        String fineAmount = formatCurrency(bookLoan.getTotalFineAmount());

        emailService.sendOverdueReminder(
                userEmail,
                userName,
                bookTitle,
                dueDate,
                overdueDays,
                fineAmount
        );

        log.info("Overdue notification sent to {} for book: {}", userEmail, bookTitle);
    }

    private void sendDueDateReminderInternal(BookLoan bookLoan) {
        String userEmail = bookLoan.getUser().getEmail();
        String userName = bookLoan.getUser().getFullName();
        String bookTitle = bookLoan.getBook().getTitle();
        String dueDate = bookLoan.getDueDate().format(DATE_FORMATTER);
        int daysUntilDue = (int) ChronoUnit.DAYS.between(LocalDate.now(), bookLoan.getDueDate());

        emailService.sendDueDateReminder(
                userEmail,
                userName,
                bookTitle,
                dueDate,
                daysUntilDue
        );

        log.info("Due date reminder sent to {} for book: {}", userEmail, bookTitle);
    }

    // ==================== EVENT LISTENERS ====================


    @EventListener
    @Async
    public void handlePaymentInitiated(PaymentInitiatedEvent event) {
        log.info("Received PaymentInitiatedEvent for payment ID: {}, type: {}",
                event.getPaymentId(), event.getPaymentType());

        try {
            String paymentTypeDisplay = getPaymentTypeDisplay(event.getPaymentType());
            String amountDisplay = formatCurrency(event.getAmount());

            // Send email with payment link
//            emailService.sendPaymentInitiatedEmail(
//                event.getUserEmail(),
//                event.getUserName(),
//                paymentTypeDisplay,
//                amountDisplay,
//                event.getCheckoutUrl(),
//                event.getTransactionId()
//            );

            log.info("Payment initiated notification sent to {}", event.getUserEmail());

        } catch (Exception e) {
            log.error("Failed to send payment initiated notification: {}", e.getMessage(), e);
        }
    }


    @EventListener
    @Async
    public void handlePaymentSuccess(PaymentSuccessEvent event) {
        log.info("Received PaymentSuccessEvent for payment ID: {}, type: {}",
                event.getPaymentId(), event.getPaymentType());

        try {
            String paymentTypeDisplay = getPaymentTypeDisplay(event.getPaymentType());
            String amountDisplay = formatCurrency(event.getAmount());

            // Send success email
//            emailService.sendPaymentSuccessEmail(
//                event.getUserEmail(),
//                event.getUserName(),
//                paymentTypeDisplay,
//                amountDisplay,
//                event.getTransactionId(),
//                event.getCompletedAt()
//            );

            log.info("Payment success notification sent to {}");

        } catch (Exception e) {
            log.error("Failed to send payment success notification: {}", e.getMessage(), e);
        }
    }


    @EventListener
    @Async
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("Received PaymentFailedEvent for payment ID: {}, type: {}",
                event.getPaymentId(), event.getPaymentType());

        try {
            String paymentTypeDisplay = getPaymentTypeDisplay(event.getPaymentType());
            String amountDisplay = formatCurrency(event.getAmount());

            // Send failure email
//            emailService.sendPaymentFailedEmail(
//                event.getUserEmail(),
//                event.getUserName(),
//                paymentTypeDisplay,
//                amountDisplay,
//                event.getFailureReason(),
//                event.getTransactionId()
//            );

            log.info("Payment failed notification sent to {}", event.getUserEmail());

        } catch (Exception e) {
            log.error("Failed to send payment failed notification: {}", e.getMessage(), e);
        }
    }

    // ==================== HELPER METHODS ====================


    private String getPaymentTypeDisplay(PaymentType paymentType) {
        return switch (paymentType) {
            case MEMBERSHIP -> "Library Membership";
            case FINE -> "Fine Payment";
            case REFUND -> "Refund";
            case OTHER -> "Payment";
        };
    }

    private String formatCurrency(Long amount) {
        if (amount == null) {
            return "0 RON";
        }
        return amount + " RON";
    }
}