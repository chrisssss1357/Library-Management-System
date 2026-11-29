package com.example.librarymanagementsystem.scheduler;

import com.example.librarymanagementsystem.service.BookLoanService;
import com.example.librarymanagementsystem.service.NotificationService;
import com.example.librarymanagementsystem.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Component
public class BookLoanScheduler {

    private static final Logger logger = LoggerFactory.getLogger(BookLoanScheduler.class);
    private static final int DUE_DATE_REMINDER_DAYS = 1; // Send reminder 3 days before due date

    private final BookLoanService bookLoanService;
    private final NotificationService notificationService;
    private final ReservationService reservationService;

    public BookLoanScheduler(BookLoanService bookLoanService,
                             NotificationService notificationService,
                             ReservationService reservationService) {
        this.bookLoanService = bookLoanService;
        this.notificationService = notificationService;
        this.reservationService = reservationService;
    }


    @Scheduled(cron = "10 * * * * *")
    public void markOverdueLoans() {
        logger.info("Starting scheduled task: marking overdue book loans");

        try {
            int updatedCount = bookLoanService.updateOverdueBookLoans();
            logger.info("Successfully marked {} book loan(s) as overdue", updatedCount);
        } catch (Exception e) {
            logger.error("Error occurred while marking overdue book loans", e);
        }
    }


    @Scheduled(cron = "10 * * * * *")
    public void expireOldReservations() {
        logger.info("Starting scheduled task: expiring old reservations");

        try {
            int expiredCount = reservationService.expireOldReservations();
            logger.info("Successfully expired {} reservation(s)", expiredCount);
        } catch (Exception e) {
            logger.error("Error occurred while expiring old reservations", e);
        }
    }
}