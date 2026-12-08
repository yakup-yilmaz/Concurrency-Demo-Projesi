package com.example.concurrency.model;

public record FlightInfo(
    String airline,
    String flightNumber,
    double price,
    String threadName,
    boolean isVirtual
) {}

