package com.busbooking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class BatchBookingRequest {
    @NotEmpty(message = "Select at least one seat")
    @Size(max = 6, message = "You can book at most 6 seats at a time")
    @Valid
    private List<BusBookingDTO> tickets;

    public List<BusBookingDTO> getTickets() { return tickets; }
    public void setTickets(List<BusBookingDTO> tickets) { this.tickets = tickets; }
}
