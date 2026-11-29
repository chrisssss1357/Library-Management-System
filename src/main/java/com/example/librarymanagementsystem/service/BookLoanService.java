package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.domain.BookLoanStatus;
import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.BookLoanException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.CheckoutStatistics;
import com.example.librarymanagementsystem.payload.dto.BookLoanDTO;
import com.example.librarymanagementsystem.payload.request.BookLoanSearchRequest;
import com.example.librarymanagementsystem.payload.request.CheckinRequest;
import com.example.librarymanagementsystem.payload.request.CheckoutRequest;
import com.example.librarymanagementsystem.payload.request.RenewalRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;


public interface BookLoanService {

    // ==================== CHECKOUT OPERATIONS ====================

    BookLoanDTO checkoutBook(CheckoutRequest checkoutRequest)
            throws BookLoanException, BookException, UserException;


    BookLoanDTO checkoutBookForUser(Long userId,
                                    CheckoutRequest checkoutRequest)
            throws BookLoanException, BookException, UserException;

    // ==================== CHECKIN OPERATIONS ====================

    BookLoanDTO checkinBook(CheckinRequest checkinRequest) throws BookLoanException;

    // ==================== RENEWAL OPERATIONS ====================

    BookLoanDTO renewCheckout(RenewalRequest renewalRequest) throws BookLoanException;

    // ==================== QUERY OPERATIONS ====================

    BookLoanDTO getBookLoanById(Long bookLoanId) throws BookLoanException;


    PageResponse<BookLoanDTO> getMyBookLoans(
            BookLoanStatus status,
            int page,
            int size
    );


    PageResponse<BookLoanDTO> getUserBookLoans(
            Long userId,
            BookLoanStatus status,
            int page, int size
    );


    PageResponse<BookLoanDTO> getBookLoans(BookLoanSearchRequest searchRequest);

    // ==================== ADMIN OPERATIONS ====================

    BookLoanDTO updateBookLoan(Long bookLoanId, com.example.librarymanagementsystem.payload.request.UpdateBookLoanRequest updateRequest) throws BookLoanException;


    int updateOverdueBookLoans();


    CheckoutStatistics getCheckoutStatistics();
}