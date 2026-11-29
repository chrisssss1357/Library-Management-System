package com.example.librarymanagementsystem.domain;

/**
 * Enum representing different types of fines in the library system
 */
public enum FineType {
    /**
     * Fine for overdue books (calculated daily)
     */
    OVERDUE,

    /**
     * Processing or administrative fees
     */
    PROCESSING
}