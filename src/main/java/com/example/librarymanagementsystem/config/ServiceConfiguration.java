package com.example.librarymanagementsystem.config;

import com.example.librarymanagementsystem.service.ReservationService;
import com.example.librarymanagementsystem.service.impl.BookLoanServiceImpl;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;


@Configuration
public class ServiceConfiguration {

    private final BookLoanServiceImpl bookLoanService;
    private final ReservationService reservationService;

    public ServiceConfiguration(BookLoanServiceImpl bookLoanService,
                                ReservationService reservationService) {
        this.bookLoanService = bookLoanService;
        this.reservationService = reservationService;
    }

    @PostConstruct
    public void init() {
        // Set ReservationService in BookLoanService after construction
        bookLoanService.setReservationService(reservationService);
    }
}