package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.modal.BookLoan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class FineCalculationService {

    @Value("${library.fine.per-day}")
    private BigDecimal finePerDay;

    @Value("${library.fine.max}")
    private BigDecimal maximumFine;

    @Value("${library.fine.grace-days}")
    private int gracePeriodDays;

    public BigDecimal calculateOverdueFine(BookLoan bookLoan) {
        LocalDate dueDate = bookLoan.getDueDate();
        LocalDate actualDate = (bookLoan.getReturnDate() != null)
                ? bookLoan.getReturnDate()
                : LocalDate.now();

        return calculateFine(dueDate, actualDate);
    }

    public BigDecimal calculateFine(LocalDate dueDate, LocalDate actualDate) {
        if (!actualDate.isAfter(dueDate)) {
            return BigDecimal.ZERO;
        }

        long overdueDays = ChronoUnit.DAYS.between(dueDate, actualDate) - gracePeriodDays;
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal fine = finePerDay.multiply(BigDecimal.valueOf(overdueDays));
        return fine.min(maximumFine);
    }

    public int calculateOverdueDays(LocalDate dueDate, LocalDate actualDate) {
        if (!actualDate.isAfter(dueDate)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(dueDate, actualDate);
    }

    public BigDecimal getFinePerDay() {
        return finePerDay;
    }

    public BigDecimal getMaximumFine() {
        return maximumFine;
    }
}