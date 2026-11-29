package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.ReservationException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.ReservationDTO;
import com.example.librarymanagementsystem.payload.request.ReservationRequest;
import com.example.librarymanagementsystem.payload.request.ReservationSearchRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;


public interface ReservationService {

    // ==================== RESERVATION OPERATIONS ====================


    ReservationDTO createReservation(ReservationRequest reservationRequest)
            throws ReservationException, BookException, UserException;


    ReservationDTO createReservationForUser(Long userId,
                                            ReservationRequest reservationRequest)
            throws ReservationException, BookException, UserException;


    ReservationDTO cancelReservation(Long reservationId) throws ReservationException;


    ReservationDTO fulfillReservation(Long reservationId) throws ReservationException, BookException, UserException;

    // ==================== QUERY OPERATIONS ====================


    ReservationDTO getReservationById(Long reservationId) throws ReservationException;


    PageResponse<ReservationDTO> searchReservations(ReservationSearchRequest searchRequest);


    PageResponse<ReservationDTO> getMyReservations(ReservationSearchRequest searchRequest);


    int getQueuePosition(Long reservationId) throws ReservationException;

    // ==================== ADMIN OPERATIONS ====================


    void processNextReservation(Long bookId);


    int expireOldReservations();


    void updateQueuePositions(Long bookId);
}