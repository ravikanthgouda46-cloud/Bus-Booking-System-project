package com.busbooking.repository;

import com.busbooking.entity.BusBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BusRepository extends JpaRepository<BusBooking, Integer> {

    List<BusBooking> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);

    List<BusBooking> findByTravelDate(LocalDate travelDate);

    List<BusBooking> findByPassengerNameIgnoreCase(String passengerName);

    // used for the duplicate seat check (same bus, same date, same seat)
    Optional<BusBooking> findByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(
            String busNumber, LocalDate travelDate, Integer seatNumber);

    List<BusBooking> findByBusNumberIgnoreCaseAndTravelDate(String busNumber, LocalDate travelDate);

    long countByBusNumberIgnoreCaseAndTravelDate(String busNumber, LocalDate travelDate);
}
