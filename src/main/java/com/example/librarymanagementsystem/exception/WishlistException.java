package com.example.librarymanagementsystem.exception;


public class WishlistException extends Exception {

    public WishlistException(String message) {
        super(message);
    }

    public WishlistException(String message, Throwable cause) {
        super(message, cause);
    }
}