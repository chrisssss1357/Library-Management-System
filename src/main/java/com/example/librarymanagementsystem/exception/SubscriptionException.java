package com.example.librarymanagementsystem.exception;


public class SubscriptionException extends Exception {

    public SubscriptionException(String message) {
        super(message);
    }

    public SubscriptionException(String message, Throwable cause) {
        super(message, cause);
    }
}