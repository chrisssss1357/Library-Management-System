package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.domain.BookLoanStatus;
import com.example.librarymanagementsystem.domain.NotificationType;
import com.example.librarymanagementsystem.modal.BookLoan;
import com.example.librarymanagementsystem.repository.BookLoanRepository;
import com.example.librarymanagementsystem.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationSchedulerService {

    private final NotificationService notificationService;
    private final BookLoanRepository bookLoanRepository;
    private final NotificationRepository notificationRepository;


    @Transactional
    @Scheduled(cron = "10 * * * * *")
    public void sendDueDateAlerts() {
        log.info("Starting due date alerts job");

        try {
            LocalDate today = LocalDate.now();
            LocalDate tomorrow = LocalDate.now().plusDays(1);

            List<BookLoan> loansDueTomorrow =
                    bookLoanRepository.findByStatusAndDueDateBetween(
                            BookLoanStatus.CHECKED_OUT,
                            tomorrow,
                            tomorrow
                    );

            int sentCount = 0;
            for (BookLoan loan : loansDueTomorrow) {

                boolean alreadySent = notificationRepository.existsByUserAndTypeAndRelatedEntityId(
                        loan.getUser(),
                        NotificationType.DUE_DATE_ALERT,
                        loan.getId()
                );

                if (alreadySent) {
                    continue;
                }

                String title = "Book Due Tomorrow";
                String message = String.format(
                        "Reminder: Your borrowed book '%s' is due tomorrow (%s). Please return it to avoid late fees.",
                        loan.getBook().getTitle(),
                        loan.getDueDate()
                );

                notificationService.createNotification(
                        loan.getUser(),
                        title,
                        message,
                        NotificationType.DUE_DATE_ALERT,
                        loan.getId()
                );

                sentCount++;
            }

            log.info("Due date alerts job completed. Sent {} notifications", sentCount);

        } catch (Exception e) {
            log.error("Error in due date alerts job", e);
        }
    }


    @Transactional
    @Scheduled(cron = "10 * * * * *")
    public void sendBookReminders() {
        log.info("Starting book reminders job");

        try {
            List<BookLoan> activeLoans = bookLoanRepository.findByStatus(BookLoanStatus.CHECKED_OUT);

            int sentCount = 0;
            LocalDate today = LocalDate.now();

            for (BookLoan loan : activeLoans) {
                long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(today, loan.getDueDate());

                if (daysRemaining <= 7 && daysRemaining >= 0) {

                    boolean alreadySent = notificationRepository.existsByUserAndTypeAndRelatedEntityId(
                            loan.getUser(),
                            NotificationType.BOOK_REMINDER,
                            loan.getId()
                    );
                    if (alreadySent) {
                        continue;
                    }

                    String title = "Book Checkout Reminder";
                    String message = String.format(
                            "Reminder: You have '%s' checked out. Due date: %s (%d days remaining).",
                            loan.getBook().getTitle(),
                            loan.getDueDate(),
                            daysRemaining
                    );

                    notificationService.createNotification(
                            loan.getUser(),
                            title,
                            message,
                            NotificationType.BOOK_REMINDER,
                            loan.getId()
                    );

                    sentCount++;
                }
            }

            log.info("Book reminders job completed. Sent {} notifications", sentCount);

        } catch (Exception e) {
            log.error("Error in book reminders job", e);
        }
    }


    @Transactional
    @Scheduled(cron = "10 * * * * *")
    public void sendOverdueNotifications() {
        log.info("Starting overdue notifications job");

        try {
            List<BookLoan> overdueLoans = bookLoanRepository.findByStatus(BookLoanStatus.OVERDUE);

            int sentCount = 0;
            LocalDate today = LocalDate.now();

            for (BookLoan loan : overdueLoans) {
                long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), today);

                boolean alreadySent = notificationRepository.existsByUserAndTypeAndRelatedEntityId(
                        loan.getUser(),
                        NotificationType.FINE_NOTIFICATION, // sau un type dedicat OVERDUE_NOTICE (mai curat)
                        loan.getId()
                );
                if (alreadySent) {
                    continue;
                }

                String title = "Overdue Book Notice";
                String message = String.format(
                        "Your book '%s' is %d day%s overdue. Please return it immediately. Late fee: %d RON. Due date was: %s",
                        loan.getBook().getTitle(),
                        daysOverdue,
                        daysOverdue == 1 ? "" : "s",
                        loan.getTotalOutstanding(),
                        loan.getDueDate()
                );

                notificationService.createNotification(
                        loan.getUser(),
                        title,
                        message,
                        NotificationType.FINE_NOTIFICATION,
                        loan.getId()
                );

                sentCount++;
            }

            log.info("Overdue notifications job completed. Sent {} notifications", sentCount);

        } catch (Exception e) {
            log.error("Error in overdue notifications job", e);
        }
    }


    public void triggerDueDateAlertsManually() {
        log.info("Manually triggering due date alerts");
        sendDueDateAlerts();
    }

    public void triggerBookRemindersManually() {
        log.info("Manually triggering book reminders");
        sendBookReminders();
    }

    public void triggerOverdueNotificationsManually() {
        log.info("Manually triggering overdue notifications");
        sendOverdueNotifications();
    }
}