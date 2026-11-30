package com.busbooking.service;

import com.busbooking.dto.BusBookingDTO;

import java.time.LocalDate;
import java.util.List;

public interface BusBookingService {
    BusBookingDTO addTicket(BusBookingDTO dto);
    List<BusBookingDTO> addTickets(List<BusBookingDTO> dtos);
    List<BusBookingDTO> getAllTickets();
    BusBookingDTO getTicketById(Integer id);
    BusBookingDTO updateTicket(Integer id, BusBookingDTO dto);
    void cancelTicket(Integer id);

    List<BusBookingDTO> getByRoute(String source, String destination);
    List<BusBookingDTO> getByDate(LocalDate travelDate);
    List<BusBookingDTO> getByPassenger(String passengerName);
}
