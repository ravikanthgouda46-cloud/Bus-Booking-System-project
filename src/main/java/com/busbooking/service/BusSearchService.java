package com.busbooking.service;

import com.busbooking.entity.Bus;
import com.busbooking.exception.BadRequestException;
import com.busbooking.exception.ResourceNotFoundException;
import com.busbooking.model.*;
import com.busbooking.repository.BusInfoRepository;
import com.busbooking.repository.BusRepository;
import com.busbooking.repository.RouteRepository;
import com.busbooking.util.SeatLayout;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class BusSearchService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final BusInfoRepository buses;
    private final BusRepository bookings;
    private final RouteRepository routes;

    public BusSearchService(BusInfoRepository buses, BusRepository bookings, RouteRepository routes) {
        this.buses = buses;
        this.bookings = bookings;
        this.routes = routes;
    }

    public List<RouteDTO> getRoutes() {
        return routes.findAll(Sort.by("source", "destination")).stream()
                .map(r -> new RouteDTO(r.getRouteId(), r.getSource(), r.getDestination(), r.getDistanceKm()))
                .collect(Collectors.toList());
    }

    public List<BusSearchResultDTO> search(String source, String destination, LocalDate date) {
        if (source == null || source.isBlank() || destination == null || destination.isBlank()) {
            throw new BadRequestException("Enter both source and destination");
        }
        if (source.trim().equalsIgnoreCase(destination.trim())) {
            throw new BadRequestException("Source and destination must be different");
        }
        checkDate(date);
        LocalTime now = LocalTime.now();
        return buses.findBySourceIgnoreCaseAndDestinationIgnoreCase(source.trim(), destination.trim()).stream()
                .filter(b -> !date.equals(LocalDate.now()) || b.getDepartureTime().isAfter(now))
                .sorted(Comparator.comparing(Bus::getDepartureTime))
                .map(b -> toResult(b, date))
                .collect(Collectors.toList());
    }

    public SeatMapDTO seatMap(String busNumber, LocalDate date) {
        checkDate(date);
        Bus bus = buses.findByBusNumberIgnoreCase(busNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found: " + busNumber));
        Set<Integer> booked = bookings.findByBusNumberIgnoreCaseAndTravelDate(bus.getBusNumber(), date).stream()
                .map(b -> b.getSeatNumber()).collect(Collectors.toSet());
        List<SeatDTO> seats = new ArrayList<>();
        for (int n = 1; n <= SeatLayout.TOTAL; n++) {
            seats.add(new SeatDTO(n, SeatLayout.label(n), SeatLayout.deck(n), SeatLayout.row(n), SeatLayout.col(n),
                    booked.contains(n), SeatLayout.fare(bus.getBaseFare(), n)));
        }
        return new SeatMapDTO(toResult(bus, date), date, seats);
    }

    private void checkDate(LocalDate date) {
        if (date == null) throw new BadRequestException("Travel date is required");
        if (date.isBefore(LocalDate.now())) throw new BadRequestException("Travel date must be today or a future date");
    }

    private BusSearchResultDTO toResult(Bus b, LocalDate date) {
        long booked = bookings.countByBusNumberIgnoreCaseAndTravelDate(b.getBusNumber(), date);
        int depMin = b.getDepartureTime().getHour() * 60 + b.getDepartureTime().getMinute();
        int arrTotal = depMin + b.getDurationMinutes();
        LocalTime arrival = LocalTime.of((arrTotal / 60) % 24, arrTotal % 60);
        return new BusSearchResultDTO(b.getBusId(), b.getBusNumber(), b.getOperator(), b.getBusType(),
                b.getSource(), b.getDestination(), b.getDepartureTime().format(HM), arrival.format(HM),
                arrTotal / (24 * 60), b.getDurationMinutes(), b.getBaseFare(), b.getBaseFare().add(java.math.BigDecimal.valueOf(200)),
                b.getRating(), b.getRatingCount(), SeatLayout.TOTAL, (int) (SeatLayout.TOTAL - booked));
    }
}
