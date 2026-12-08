package com.example.concurrency.model;

public record TravelPlanResponse(
    FlightInfo flight,
    HotelInfo hotel,
    CarRentalInfo car,
    double totalPrice,
    long durationMs,
    String executionType
) {}

