package com.example.librarymanagementsystem.mapper;

import com.example.librarymanagementsystem.modal.BookLoan;

import com.example.librarymanagementsystem.payload.dto.BookLoanDTO;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import com.example.librarymanagementsystem.modal.Fine;
import com.example.librarymanagementsystem.domain.FineStatus;
import com.example.librarymanagementsystem.domain.FineType;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;


@Component
public class BookLoanMapper {


    public BookLoanDTO toDTO(BookLoan bookLoan) {
        if (bookLoan == null) {
            return null;
        }

        BookLoanDTO dto = new BookLoanDTO();
        dto.setId(bookLoan.getId());

        // User information
        if (bookLoan.getUser() != null) {
            dto.setUserId(bookLoan.getUser().getId());
            dto.setUserName(bookLoan.getUser().getFullName());
            dto.setUserEmail(bookLoan.getUser().getEmail());
        }

        // Book information
        if (bookLoan.getBook() != null) {
            dto.setBookId(bookLoan.getBook().getId());
            dto.setBookTitle(bookLoan.getBook().getTitle());
            dto.setBookIsbn(bookLoan.getBook().getIsbn());
            dto.setBookAuthor(bookLoan.getBook().getAuthor());
            dto.setBookCoverImage(bookLoan.getBook().getCoverImageUrl());
        }

        // Book loan details
        dto.setType(bookLoan.getType());
        dto.setStatus(bookLoan.getStatus());
        dto.setCheckoutDate(bookLoan.getCheckoutDate());
        dto.setDueDate(bookLoan.getDueDate());
        dto.setRemainingDays(
                ChronoUnit.DAYS.between(
                        LocalDate.now(),
                        bookLoan.getDueDate()
                )
        );
        dto.setReturnDate(bookLoan.getReturnDate());
        dto.setRenewalCount(bookLoan.getRenewalCount());
        dto.setMaxRenewals(bookLoan.getMaxRenewals());

        dto.setNotes(bookLoan.getNotes());
        dto.setIsOverdue(bookLoan.getIsOverdue());
        dto.setOverdueDays(bookLoan.getOverdueDays());
        dto.setCreatedAt(bookLoan.getCreatedAt());
        dto.setUpdatedAt(bookLoan.getUpdatedAt());

        boolean hasAnyFine = bookLoan.getFines() != null && !bookLoan.getFines().isEmpty();
        long outstanding = 0L;
        Long overdueFineId = null;
        if (hasAnyFine) {
            outstanding = bookLoan.getFines().stream()
                    .filter(f -> f.getStatus() == FineStatus.PENDING || f.getStatus() == FineStatus.PARTIALLY_PAID)
                    .mapToLong(Fine::getAmountOutstanding)
                    .sum();
            overdueFineId = bookLoan.getFines().stream()
                    .filter(f -> f.getType() == FineType.OVERDUE)
                    .filter(f -> f.getStatus() == FineStatus.PENDING || f.getStatus() == FineStatus.PARTIALLY_PAID)
                    .findFirst()
                    .map(Fine::getId)
                    .orElse(null);
        }
        dto.setFineAmount(BigDecimal.valueOf(outstanding));
        dto.setFinePaid(hasAnyFine && outstanding == 0);
        dto.setOverdueFineId(overdueFineId);

        return dto;
    }
}