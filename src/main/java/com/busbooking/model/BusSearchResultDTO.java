package com.busbooking.model;

import java.math.BigDecimal;

public record BusSearchResultDTO(Integer busId, String busNumber, String operator, String busType,
                                 String source, String destination, String departureTime, String arrivalTime,
                                 int dayOffset, int durationMinutes, BigDecimal minFare, BigDecimal maxFare,
                                 BigDecimal rating, int ratingCount, int totalSeats, int availableSeats) {
}
