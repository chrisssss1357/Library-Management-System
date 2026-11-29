package com.example.librarymanagementsystem.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.example.librarymanagementsystem.domain.BookLoanStatus;
import com.example.librarymanagementsystem.domain.BookLoanType;
import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.BookLoanException;
import com.example.librarymanagementsystem.exception.SubscriptionException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.mapper.BookLoanMapper;
import com.example.librarymanagementsystem.modal.Book;
import com.example.librarymanagementsystem.modal.BookLoan;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.CheckoutStatistics;
import com.example.librarymanagementsystem.payload.dto.BookLoanDTO;
import com.example.librarymanagementsystem.payload.dto.SubscriptionDTO;
import com.example.librarymanagementsystem.payload.request.BookLoanSearchRequest;
import com.example.librarymanagementsystem.payload.request.CheckinRequest;
import com.example.librarymanagementsystem.payload.request.CheckoutRequest;
import com.example.librarymanagementsystem.payload.request.RenewalRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;
import com.example.librarymanagementsystem.repository.BookLoanRepository;
import com.example.librarymanagementsystem.repository.BookRepository;
import com.example.librarymanagementsystem.repository.UserRepository;
import com.example.librarymanagementsystem.service.BookLoanService;
import com.example.librarymanagementsystem.service.FineCalculationService;
import com.example.librarymanagementsystem.service.ReservationService;
import com.example.librarymanagementsystem.service.SubscriptionService;
import com.example.librarymanagementsystem.repository.FineRepository;
import com.example.librarymanagementsystem.modal.Fine;
import com.example.librarymanagementsystem.domain.FineType;
import com.example.librarymanagementsystem.domain.FineStatus;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;


@Service
@Transactional
@RequiredArgsConstructor
public class BookLoanServiceImpl implements BookLoanService {

    private final BookLoanRepository bookLoanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BookLoanMapper bookLoanMapper;
    private final FineCalculationService fineCalculationService;
    private final SubscriptionService subscriptionService;
    private final FineRepository fineRepository;

    private ReservationService reservationService;

    private static final int MAX_ACTIVE_CHECKOUTS = 5;
    private static final int DEFAULT_CHECKOUT_DAYS = 14;



    public void setReservationService(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    // ==================== CHECKOUT OPERATIONS ====================

    @Override
    public BookLoanDTO checkoutBook(CheckoutRequest checkoutRequest)
            throws BookLoanException, BookException, UserException {
        User currentUser = getCurrentAuthenticatedUser();
        return checkoutBookForUser(currentUser.getId(), checkoutRequest);
    }

    @Override
    public BookLoanDTO checkoutBookForUser(Long userId,
                                           CheckoutRequest checkoutRequest)
            throws BookLoanException, BookException, UserException {

        // 1. Validate user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserException("User not found with id: " + userId));

        // 2. Validate user has active subscription
        SubscriptionDTO subscription;
        try {
            subscription = subscriptionService.getUsersActiveSubscription(userId);
        } catch (SubscriptionException e) {
            throw new BookLoanException(
                    "No active subscription found. Please subscribe to checkout books. " +
                            "Visit /api/subscriptions/subscribe to get started.", e);
        }



        // 3. Validate book exists and is available
        Book book = bookRepository.findById(checkoutRequest.getBookId())
                .orElseThrow(() -> new BookException("Book not found with id: " + checkoutRequest.getBookId()));

        if (!book.getActive()) {
            throw new BookLoanException("Book is not active and cannot be checked out");
        }

        if (book.getAvailableCopies() <= 0) {
            throw new BookLoanException("Book is not available for checkout. No copies available.");
        }

        // 4. Check if user already has this book checked out
        if (bookLoanRepository.hasActiveCheckout(userId, book.getId())) {
            throw new BookLoanException("User already has this book checked out");
        }

        // 5. Check user's active checkout limit (enforced by subscription)
        long activeCheckouts = bookLoanRepository.countActiveBookLoansByUser(userId);
        int maxBooksAllowed = subscription.getMaxBooksAllowed();

        if (activeCheckouts >= maxBooksAllowed) {
            throw new BookLoanException(
                    "You have reached your subscription limit of " + maxBooksAllowed + " active checkouts. " +
                            "Your current plan: " + subscription.getPlanName() + ". " +
                            "Please return books or upgrade your subscription for more checkouts.");
        }

        // 6. Check for overdue books
        long overdueCount = bookLoanRepository.countOverdueBookLoansByUser(userId);
        if (overdueCount > 0) {
            throw new BookLoanException(
                    "User has " + overdueCount + " overdue book(s). Cannot checkout until books are returned.");
        }


        // 8. Create book loan
        BookLoan bookLoan = new BookLoan();
        bookLoan.setUser(user);
        bookLoan.setBook(book);
        bookLoan.setType(BookLoanType.CHECKOUT);
        bookLoan.setStatus(BookLoanStatus.CHECKED_OUT);
        bookLoan.setCheckoutDate(LocalDate.now());

        // Use subscription's maxDaysPerBook if no specific checkout days requested
        int checkoutDays = checkoutRequest.getCheckoutDays() != null
                ? Math.min(checkoutRequest.getCheckoutDays(), subscription.getMaxDaysPerBook())
                : subscription.getMaxDaysPerBook();
        bookLoan.setDueDate(LocalDate.now().plusDays(checkoutDays));

        bookLoan.setRenewalCount(0);
        bookLoan.setMaxRenewals(2);

        bookLoan.setNotes(checkoutRequest.getNotes());
        bookLoan.setIsOverdue(false);
        bookLoan.setOverdueDays(0);

        // 9. Update book available copies
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        // 10. Save book loan
        BookLoan savedBookLoan = bookLoanRepository.save(bookLoan);

        return bookLoanMapper.toDTO(savedBookLoan);
    }

    // ==================== CHECKIN OPERATIONS ====================

    @Override
    public BookLoanDTO checkinBook(CheckinRequest checkinRequest) throws BookLoanException {

        // 1. Validate book loan exists
        BookLoan bookLoan = bookLoanRepository.findById(checkinRequest.getBookLoanId())
                .orElseThrow(() -> new BookLoanException(
                        "Book loan not found with id: " + checkinRequest.getBookLoanId()));

        // 2. Check if already returned
        if (!bookLoan.isActive()) {
            throw new BookLoanException("Book has already been returned");
        }

        // 3. Set return date
        bookLoan.setReturnDate(LocalDate.now());

        // 4. Update status based on condition
        BookLoanStatus condition = checkinRequest.getCondition();
        if (condition == null) {
            condition = BookLoanStatus.RETURNED;
        }

        // Validate condition is a valid return status
        if (condition != BookLoanStatus.RETURNED
                && condition != BookLoanStatus.LOST
                && condition != BookLoanStatus.DAMAGED) {
            throw new BookLoanException("Invalid return condition. Must be RETURNED, LOST, or DAMAGED");
        }

        bookLoan.setStatus(condition);

        // 5. Calculate and apply fines
        BigDecimal fine = BigDecimal.ZERO;

        // Overdue fine
        if (LocalDate.now().isAfter(bookLoan.getDueDate())) {
            fine = fineCalculationService.calculateOverdueFine(bookLoan);
            int overdueDays = fineCalculationService.calculateOverdueDays(
                    bookLoan.getDueDate(), LocalDate.now());
            bookLoan.setOverdueDays(overdueDays);
        }

        if (fine.compareTo(BigDecimal.ZERO) > 0) {

            List<Fine> existing = fineRepository
                    .findByBookLoanIdAndType(bookLoan.getId(), FineType.OVERDUE);

            if (existing != null && !existing.isEmpty()) {
                Fine f = existing.get(0);

                f.setAmount(fine.longValue());

                if (f.getStatus() != FineStatus.PAID &&
                        f.getStatus() != FineStatus.WAIVED) {

                    f.setStatus(
                            f.getAmountOutstanding() > 0
                                    ? f.getStatus()
                                    : FineStatus.PAID
                    );
                }

                fineRepository.save(f);

            } else {
                Fine overdueFine = Fine.builder()
                        .bookLoan(bookLoan)
                        .user(bookLoan.getUser())
                        .type(FineType.OVERDUE)
                        .amount(fine.longValue())
                        .amountPaid(0L)
                        .status(FineStatus.PENDING)
                        .reason("Overdue book return")
                        .notes("Automatically generated fine")
                        .build();

                Fine saved = fineRepository.save(overdueFine);
            }
        }

        bookLoan.setIsOverdue(false);
        bookLoan.setOverdueDays(0);

        // 6. Update notes
        if (checkinRequest.getNotes() != null) {
            String existingNotes = bookLoan.getNotes() != null ? bookLoan.getNotes() + "\n" : "";
            bookLoan.setNotes(existingNotes + "Return: " + checkinRequest.getNotes());
        }

        // 7. Update book available copies (only if not lost)
        if (condition != BookLoanStatus.LOST) {
            Book book = bookLoan.getBook();
            book.setAvailableCopies(book.getAvailableCopies() + 1);
            bookRepository.save(book);

            // 7a. Process next reservation if book became available
            processNextReservation(book.getId());
        }

        // 8. Save book loan
        BookLoan savedBookLoan = bookLoanRepository.save(bookLoan);

        return bookLoanMapper.toDTO(savedBookLoan);
    }

    // ==================== RENEWAL OPERATIONS ====================

    @Override
    public BookLoanDTO renewCheckout(RenewalRequest renewalRequest) throws BookLoanException {

        // 1. Validate book loan exists
        BookLoan bookLoan = bookLoanRepository.findById(renewalRequest.getBookLoanId())
                .orElseThrow(() -> new BookLoanException(
                        "Book loan not found with id: " + renewalRequest.getBookLoanId()));

        // 2. Check if can be renewed
        if (!bookLoan.canRenew()) {
            if (bookLoan.getIsOverdue()) {
                throw new BookLoanException("Cannot renew overdue book. Please return it.");
            }
            if (bookLoan.getRenewalCount() >= bookLoan.getMaxRenewals()) {
                throw new BookLoanException(
                        "Maximum renewal limit reached (" + bookLoan.getMaxRenewals() + ")");
            }
            throw new BookLoanException("Book cannot be renewed");
        }

        // 3. Update due date
        int extensionDays = renewalRequest.getExtensionDays() != null
                ? renewalRequest.getExtensionDays()
                : DEFAULT_CHECKOUT_DAYS;
        bookLoan.setDueDate(bookLoan.getDueDate().plusDays(extensionDays));

        // 4. Increment renewal count
        bookLoan.setRenewalCount(bookLoan.getRenewalCount() + 1);

        // 5. Update notes
        if (renewalRequest.getNotes() != null) {
            String existingNotes = bookLoan.getNotes() != null ? bookLoan.getNotes() + "\n" : "";
            bookLoan.setNotes(existingNotes + "Renewal: " + renewalRequest.getNotes());
        }

        // 6. Save book loan
        BookLoan savedBookLoan = bookLoanRepository.save(bookLoan);

        return bookLoanMapper.toDTO(savedBookLoan);
    }

    // ==================== QUERY OPERATIONS ====================

    @Override
    public BookLoanDTO getBookLoanById(Long bookLoanId) throws BookLoanException {
        BookLoan bookLoan = bookLoanRepository.findById(bookLoanId)
                .orElseThrow(() -> new BookLoanException("Book loan not found with id: " + bookLoanId));
        return bookLoanMapper.toDTO(bookLoan);
    }

    @Override
    public PageResponse<BookLoanDTO> getMyBookLoans(BookLoanStatus status, int page, int size) {
        User currentUser = getCurrentAuthenticatedUser();
        return getUserBookLoans(currentUser.getId(), status, page, size);
    }

    @Override
    public PageResponse<BookLoanDTO> getUserBookLoans(Long userId,
                                                      BookLoanStatus status,
                                                      int page, int size) {

        Page<BookLoan> bookLoanPage;

        if (status != null) {
            // loans for the requested userId with status
            Pageable pageable = PageRequest.of(page, size, Sort.by("dueDate").ascending());
            bookLoanPage = bookLoanRepository.findByUserIdAndStatus(userId, status, pageable);
        } else {
            // all loans for userId
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            bookLoanPage = bookLoanRepository.findByUserId(userId, pageable);
        }

        return convertToPageResponse(bookLoanPage);
    }






    @Override
    public PageResponse<BookLoanDTO> getBookLoans(BookLoanSearchRequest searchRequest) {

        // 1️⃣ Build pageable with sorting, size, etc.
        Pageable pageable = createPageable(
                searchRequest.getPage(),
                searchRequest.getSize(),
                searchRequest.getSortBy(),
                searchRequest.getSortDirection()
        );

        Page<BookLoan> bookLoanPage;

        // 2️⃣ Apply filtering logic dynamically
        if (Boolean.TRUE.equals(searchRequest.getOverdueOnly())) {
            // Fetch overdue loans
            bookLoanPage = bookLoanRepository.findOverdueBookLoans(LocalDate.now(), pageable);
        }

        else if (searchRequest.getUserId() != null) {
            // Fetch loans by specific user
            bookLoanPage = bookLoanRepository.findByUserId(searchRequest.getUserId(), pageable);
        }
        else if (searchRequest.getBookId() != null) {
            // Fetch loans by specific book
            bookLoanPage = bookLoanRepository.findByBookId(searchRequest.getBookId(), pageable);
        }
        else if (searchRequest.getStatus() != null) {
            // Fetch loans by loan status
            bookLoanPage = bookLoanRepository.findByStatus(searchRequest.getStatus(), pageable);
        }
        else if (searchRequest.getStartDate() != null && searchRequest.getEndDate() != null) {
            // Fetch loans within date range
            bookLoanPage = bookLoanRepository.findBookLoansByDateRange(
                    searchRequest.getStartDate(),
                    searchRequest.getEndDate(),
                    pageable
            );
        }
        else {
            // Default: return all loans
            bookLoanPage = bookLoanRepository.findAll(pageable);
        }

        // 3️⃣ Convert entities to DTOs and wrap in response object
        return convertToPageResponse(bookLoanPage);
    }



    // ==================== ADMIN OPERATIONS ====================

    @Override
    public BookLoanDTO updateBookLoan(Long bookLoanId, com.example.librarymanagementsystem.payload.request.UpdateBookLoanRequest updateRequest) throws BookLoanException {
        // 1. Validate book loan exists
        BookLoan bookLoan = bookLoanRepository.findById(bookLoanId)
                .orElseThrow(() -> new BookLoanException("Book loan not found with id: " + bookLoanId));

        // 2. Update fields if provided (null values are ignored)
        if (updateRequest.getStatus() != null) {
            bookLoan.setStatus(updateRequest.getStatus());
        }

        if (updateRequest.getDueDate() != null) {
            bookLoan.setDueDate(updateRequest.getDueDate());
        }

        if (updateRequest.getReturnDate() != null) {
            bookLoan.setReturnDate(updateRequest.getReturnDate());
        }

        if (updateRequest.getMaxRenewals() != null) {
            bookLoan.setMaxRenewals(updateRequest.getMaxRenewals());
        }



        if (updateRequest.getNotes() != null) {
            String existingNotes = bookLoan.getNotes() != null ? bookLoan.getNotes() + "\n" : "";
            bookLoan.setNotes(existingNotes + "Admin update: " + updateRequest.getNotes());
        }

        // 3. Save and return
        BookLoan savedBookLoan = bookLoanRepository.save(bookLoan);
        return bookLoanMapper.toDTO(savedBookLoan);
    }

    @Override
    public int updateOverdueBookLoans() {
        Pageable pageable = PageRequest.of(0, 1000);
        Page<BookLoan> overduePage = bookLoanRepository.findOverdueBookLoans(LocalDate.now(), pageable);

        int updateCount = 0;

        for (BookLoan bookLoan : overduePage.getContent()) {
            // marchează doar împrumuturile active
            if (bookLoan.getStatus() == BookLoanStatus.CHECKED_OUT || bookLoan.getStatus() == BookLoanStatus.OVERDUE) {

                bookLoan.setStatus(BookLoanStatus.OVERDUE);
                bookLoan.setIsOverdue(true);

                int overdueDays = fineCalculationService.calculateOverdueDays(
                        bookLoan.getDueDate(), LocalDate.now()
                );
                bookLoan.setOverdueDays(overdueDays);

                BigDecimal fineAmount = fineCalculationService.calculateOverdueFine(bookLoan);

                // ====== CREATE / UPDATE Fine (OVERDUE) ======
                if (fineAmount.compareTo(BigDecimal.ZERO) > 0) {
                    List<Fine> existing = fineRepository.findByBookLoanIdAndType(bookLoan.getId(), FineType.OVERDUE);

                    if (existing != null && !existing.isEmpty()) {
                        Fine fine = existing.get(0);

                        // actualizăm suma totală a amenzii
                        fine.setAmount(fineAmount.longValue());

                        // dacă era plătită/waived, nu o stricăm automat (opțional)
                        if (fine.getStatus() == FineStatus.PAID || fine.getStatus() == FineStatus.WAIVED) {
                            // nu facem nimic
                        } else {
                            // păstrăm PENDING / PARTIALLY_PAID
                            fine.setStatus(fine.getAmountOutstanding() > 0 ? fine.getStatus() : FineStatus.PAID);
                        }

                        fineRepository.save(fine);
                    } else {
                        Fine fine = Fine.builder()
                                .bookLoan(bookLoan)
                                .user(bookLoan.getUser())
                                .type(FineType.OVERDUE)
                                .amount(fineAmount.longValue())
                                .amountPaid(0L)
                                .status(FineStatus.PENDING)
                                .reason("Overdue book")
                                .notes("Auto-generated when loan became overdue")
                                .build();

                        fineRepository.save(fine);
                    }
                }

                bookLoanRepository.save(bookLoan);
                updateCount++;
            }
        }

        return updateCount;
    }

    @Override
    public CheckoutStatistics getCheckoutStatistics() {
        long totalCheckouts = bookLoanRepository.count();

        long activeCheckouts = bookLoanRepository.findAll().stream()
                .filter(BookLoan::isActive)
                .count();

        long overdueCheckouts = bookLoanRepository
                .findOverdueBookLoans(LocalDate.now(), PageRequest.of(0, Integer.MAX_VALUE))
                .getTotalElements();

        long totalReturns = bookLoanRepository.findByStatus(
                        BookLoanStatus.RETURNED, PageRequest.of(0, Integer.MAX_VALUE))
                .getTotalElements();

        return new CheckoutStatistics(
                totalCheckouts,
                activeCheckouts,
                overdueCheckouts,
                totalReturns,
                null,
                0
        );
    }

    // ==================== HELPER METHODS ====================

    private User getCurrentAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("Authenticated user not found");
        }
        return user;
    }

    private Pageable createPageable(int page, int size, String sortBy, String sortDirection) {
        size = Math.min(size, 100);
        size = Math.max(size, 1);

        Sort sort = sortDirection.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        return PageRequest.of(page, size, sort);
    }

    private PageResponse<BookLoanDTO> convertToPageResponse(Page<BookLoan> bookLoanPage) {
        List<BookLoanDTO> bookLoanDTOs = bookLoanPage.getContent()
                .stream()
                .map(bookLoanMapper::toDTO)
                .collect(Collectors.toList());

        return new PageResponse<>(
                bookLoanDTOs,
                bookLoanPage.getNumber(),
                bookLoanPage.getSize(),
                bookLoanPage.getTotalElements(),
                bookLoanPage.getTotalPages(),
                bookLoanPage.isLast(),
                bookLoanPage.isFirst(),
                bookLoanPage.isEmpty()
        );
    }


    private void processNextReservation(Long bookId) {
        if (reservationService != null) {
            try {
                reservationService.processNextReservation(bookId);
            } catch (Exception e) {
                // Log but don't fail the check-in process
                System.err.println("Failed to process reservation for book " + bookId + ": " + e.getMessage());
            }
        }
    }
}