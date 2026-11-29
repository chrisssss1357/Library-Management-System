package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.exception.WishlistException;
import com.example.librarymanagementsystem.modal.User;
import com.example.librarymanagementsystem.payload.dto.WishlistDTO;
import com.example.librarymanagementsystem.payload.response.PageResponse;


public interface WishlistService {




    WishlistDTO addToWishlist(Long bookId, String notes) throws BookException, WishlistException, UserException;


    void removeFromWishlist(Long bookId) throws WishlistException, UserException;


    PageResponse<WishlistDTO> getMyWishlist(int page, int size) throws UserException;


    PageResponse<WishlistDTO> getUserWishlist(Long userId, int page, int size);


    boolean isBookInWishlist(Long bookId) throws UserException;


    WishlistDTO updateWishlistNotes(Long bookId, String notes) throws WishlistException, UserException;


    Long getMyWishlistCount() throws UserException;


    Long getBookWishlistCount(Long bookId);
}