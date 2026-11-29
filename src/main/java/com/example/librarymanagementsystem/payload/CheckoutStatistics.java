package com.example.librarymanagementsystem.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutStatistics {
    private long totalCheckouts;
    private long activeCheckouts;
    private long overdueCheckouts;
    private long totalReturns;
    private BigDecimal totalUnpaidFines;
    private long transactionsWithFines;
}