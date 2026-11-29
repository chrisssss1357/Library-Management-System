package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.BookReviewException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.BookRatingStatisticsDTO;
import com.example.librarymanagementsystem.payload.dto.BookReviewDTO;
import com.example.librarymanagementsystem.payload.request.CreateReviewRequest;
import com.example.librarymanagementsystem.payload.request.UpdateReviewRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;


public interface BookReviewService {


    BookReviewDTO createReview(CreateReviewRequest request) throws BookReviewException, BookException, UserException;


    BookReviewDTO updateReview(Long reviewId, UpdateReviewRequest request) throws BookReviewException;


    void deleteReview(Long reviewId) throws BookReviewException;


    BookReviewDTO getReviewById(Long reviewId) throws BookReviewException;


    PageResponse<BookReviewDTO> getReviewsByBookWithFilter(
            Long bookId,
            com.example.librarymanagementsystem.domain.ReviewFilterType filterType,
            Integer rating,
            int page,
            int size);


    PageResponse<BookReviewDTO> getMyReviews(int page, int size);


    PageResponse<BookReviewDTO> getReviewsByUser(Long userId, int page, int size);


    BookRatingStatisticsDTO getRatingStatistics(Long bookId) throws BookException;


    BookReviewDTO markReviewAsHelpful(Long reviewId) throws BookReviewException;


    boolean canUserReviewBook(Long bookId);


    boolean canUserReviewBook(Long userId, Long bookId);


    long getTotalReviewCount();
}