package com.busbooking.model;

import java.math.BigDecimal;

public record SeatDTO(int seatNumber, String label, String deck, int row, int col, boolean booked, BigDecimal fare) {
}
