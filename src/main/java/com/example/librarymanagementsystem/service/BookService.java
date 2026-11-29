package com.example.librarymanagementsystem.service;

import com.example.librarymanagementsystem.exception.BookException;
import com.example.librarymanagementsystem.exception.UserException;
import com.example.librarymanagementsystem.payload.dto.BookDTO;
import com.example.librarymanagementsystem.payload.request.BookSearchRequest;
import com.example.librarymanagementsystem.payload.response.PageResponse;

import java.util.List;


public interface BookService {

    // ==================== CRUD OPERATIONS ====================


    BookDTO createBook(BookDTO bookDTO) throws BookException;


    List<BookDTO> createBooksBulk(List<BookDTO> bookDTOs) throws BookException;


    BookDTO getBookById(Long bookId) throws BookException, UserException;


    BookDTO getBookByIsbn(String isbn) throws BookException;


    BookDTO updateBook(Long bookId, BookDTO bookDTO) throws BookException;


    void deleteBook(Long bookId) throws BookException;


    void hardDeleteBook(Long bookId) throws BookException;

    // ==================== UNIFIED SEARCH ====================


    PageResponse<BookDTO> searchBooksWithFilters(
            BookSearchRequest searchRequest);

    // ==================== STATISTICS ====================


    long getTotalActiveBooks();


    long getTotalAvailableBooks();
}