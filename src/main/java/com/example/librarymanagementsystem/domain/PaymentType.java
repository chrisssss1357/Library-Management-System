package com.example.librarymanagementsystem.domain;

/**
 * Enum representing the type/purpose of a payment
 */
public enum PaymentType {
    /**
     * Payment for overdue book fine
     */
    FINE,

    /**
     * Payment for library membership fee
     */
    MEMBERSHIP,

    /**
     * Refund issued to user
     */
    REFUND,

    /**
     * Other miscellaneous payments
     */
    OTHER
}