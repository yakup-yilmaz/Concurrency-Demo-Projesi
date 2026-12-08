package com.example.concurrency.model;

public record CarRentalInfo(
    String company,
    String carModel,
    double price,
    String threadName,
    boolean isVirtual
) {}

