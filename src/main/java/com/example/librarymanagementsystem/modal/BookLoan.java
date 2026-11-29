package com.example.librarymanagementsystem.modal;

import com.example.librarymanagementsystem.domain.BookLoanStatus;
import com.example.librarymanagementsystem.domain.BookLoanType;
import com.example.librarymanagementsystem.domain.FineStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "book_loans", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_book_id", columnList = "book_id"),
        @Index(name = "idx_status", columnList = "status"),
        @Index(name = "idx_due_date", columnList = "due_date"),
        @Index(name = "idx_checkout_date", columnList = "checkout_date")
})
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class BookLoan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "User is mandatory")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull(message = "Book is mandatory")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @NotNull(message = "Loan type is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookLoanType type;

    @NotNull(message = "Loan status is mandatory")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookLoanStatus status;

    @NotNull(message = "Checkout date is mandatory")
    @Column(name = "checkout_date", nullable = false)
    private LocalDate checkoutDate;

    @NotNull(message = "Due date is mandatory")
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Column(name = "renewal_count", nullable = false)
    private Integer renewalCount = 0;

    @Column(name = "max_renewals", nullable = false)
    private Integer maxRenewals = 2; // Default: allow 2 renewals

    // ==================== FINE TRACKING ====================
    // New approach: Separate Fine entities for better financial tracking
    @OneToMany(mappedBy = "bookLoan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Fine> fines = new ArrayList<>();


    @Column(length = 500)
    private String notes;

    @Column(name = "is_overdue", nullable = false)
    private Boolean isOverdue = false;

    @Column(name = "overdue_days")
    private Integer overdueDays = 0;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;


    public boolean canRenew() {
        return status == BookLoanStatus.CHECKED_OUT
                && !isOverdue
                && renewalCount < maxRenewals;
    }


    public boolean isActive() {
        return status == BookLoanStatus.CHECKED_OUT
                || status == BookLoanStatus.OVERDUE;
    }


    public long getDaysUntilDue() {
        return LocalDate.now().datesUntil(dueDate).count();
    }

    // ==================== FINE-RELATED HELPER METHODS ====================


    public long getTotalFineAmount() {
        return fines.stream()
                .mapToLong(Fine::getAmount)
                .sum();
    }


    @Transient
    public long getTotalOutstanding() {
        if (fines == null) return 0L;

        return fines.stream()
                .filter(f -> f.getStatus() != FineStatus.PAID)
                .mapToLong(Fine::getAmountOutstanding)
                .sum();
    }




}