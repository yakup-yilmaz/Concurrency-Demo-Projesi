package com.example.concurrency.model;

public record HotelInfo(
    String hotelName,
    int nights,
    double price,
    String threadName,
    boolean isVirtual
) {}

