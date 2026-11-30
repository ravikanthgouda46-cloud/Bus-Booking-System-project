package com.busbooking.model;

import java.time.LocalDate;
import java.util.List;

public record SeatMapDTO(BusSearchResultDTO bus, LocalDate travelDate, List<SeatDTO> seats) {
}
