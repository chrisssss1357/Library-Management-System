package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.domain.FineStatus;
import com.example.librarymanagementsystem.domain.FineType;
import com.example.librarymanagementsystem.exception.FineException;
import com.example.librarymanagementsystem.exception.BookLoanException;
import com.example.librarymanagementsystem.exception.PaymentException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.FineDTO;
import com.example.librarymanagementsystem.payload.request.CreateFineRequest;
import com.example.librarymanagementsystem.payload.request.PayFineRequest;
import com.example.librarymanagementsystem.payload.request.WaiveFineRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;
import com.example.librarymanagementsystem.payload.response.PaymentInitiateResponse;


public interface FineService {

    // ==================== CREATE OPERATIONS ====================


    FineDTO createFine(CreateFineRequest createRequest) throws BookLoanException;




    PaymentInitiateResponse payFineFully(Long fineId, String transactionId) throws FineException, PaymentException;


    void markFineAsPaid(Long fineId, Long amount, String transactionId);

    // ==================== WAIVER OPERATIONS ====================


    FineDTO waiveFine(WaiveFineRequest waiveRequest) throws FineException;

    // ==================== QUERY OPERATIONS ====================


    FineDTO getFineById(Long fineId) throws FineException;


    java.util.List<FineDTO> getFinesByBookLoanId(Long bookLoanId);



    java.util.List<FineDTO> getMyFines(
            FineStatus status,
            FineType type
    );



    PageResponse<FineDTO> getAllFines(
            FineStatus status,
            FineType type,
            Long userId,
            int page,
            int size
    );


    // ==================== AGGREGATION OPERATIONS ====================


    Long getMyTotalUnpaidFines();


    Long getTotalUnpaidFinesByUserId(Long userId);


    Long getTotalCollectedFines();


    Long getTotalOutstandingFines();

    // ==================== VALIDATION OPERATIONS ====================


    boolean hasUnpaidFines(Long userId);


    void deleteFine(Long fineId) throws FineException;
}