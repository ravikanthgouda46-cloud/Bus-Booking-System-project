package com.busbooking.service;

import com.busbooking.dto.BusBookingDTO;
import com.busbooking.entity.BusBooking;
import com.busbooking.exception.BadRequestException;
import com.busbooking.exception.ResourceNotFoundException;
import com.busbooking.repository.BusInfoRepository;
import com.busbooking.repository.BusRepository;
import java.time.LocalTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class BusBookingServiceImpl implements BusBookingService {

    private final BusRepository repository;
    private final BusInfoRepository busInfo;

    public BusBookingServiceImpl(BusRepository repository, BusInfoRepository busInfo) {
        this.repository = repository;
        this.busInfo = busInfo;
    }

    @Override
    public List<BusBookingDTO> addTickets(List<BusBookingDTO> dtos) {
        // all-or-nothing: any failure rolls back the whole transaction
        return dtos.stream().map(this::addTicket).collect(Collectors.toList());
    }

    @Override
    public BusBookingDTO addTicket(BusBookingDTO dto) {
        validate(dto, null);
        return toDto(repository.save(toEntity(new BusBooking(), dto)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> getAllTickets() {
        return repository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BusBookingDTO getTicketById(Integer id) {
        return toDto(find(id));
    }

    @Override
    public BusBookingDTO updateTicket(Integer id, BusBookingDTO dto) {
        BusBooking existing = find(id);
        validate(dto, id);
        return toDto(repository.save(toEntity(existing, dto)));
    }

    @Override
    public void cancelTicket(Integer id) {
        repository.delete(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> getByRoute(String source, String destination) {
        if (isBlank(source) || isBlank(destination)) {
            throw new BadRequestException("Both source and dest are required");
        }
        return repository.findBySourceIgnoreCaseAndDestinationIgnoreCase(source.trim(), destination.trim())
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> getByDate(LocalDate travelDate) {
        return repository.findByTravelDate(travelDate).stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusBookingDTO> getByPassenger(String passengerName) {
        if (isBlank(passengerName)) {
            throw new BadRequestException("Passenger name is required");
        }
        return repository.findByPassengerNameIgnoreCase(passengerName.trim())
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    // ---------------- business rules ----------------
    private void validate(BusBookingDTO dto, Integer currentId) {
        if (dto.getSource().trim().equalsIgnoreCase(dto.getDestination().trim())) {
            throw new BadRequestException("Source and destination must be different");
        }
        if (dto.getSeatNumber() < 1 || dto.getSeatNumber() > 50) {
            throw new BadRequestException("Seat number must be between 1 and 50");
        }
        if (dto.getTravelDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Travel date must be today or a future date");
        }
        busInfo.findByBusNumberIgnoreCase(dto.getBusNumber().trim()).ifPresent(bus -> {
            if (!bus.getSource().equalsIgnoreCase(dto.getSource().trim())
                    || !bus.getDestination().equalsIgnoreCase(dto.getDestination().trim())) {
                throw new BadRequestException("Bus " + bus.getBusNumber() + " runs " + bus.getSource() + " to " + bus.getDestination());
            }
            if (dto.getTravelDate().equals(LocalDate.now()) && !bus.getDepartureTime().isAfter(LocalTime.now())) {
                throw new BadRequestException("Bus " + bus.getBusNumber() + " has already departed today");
            }
        });
        Optional<BusBooking> clash = repository.findByBusNumberIgnoreCaseAndTravelDateAndSeatNumber(
                dto.getBusNumber().trim(), dto.getTravelDate(), dto.getSeatNumber());
        if (clash.isPresent() && !clash.get().getBookingId().equals(currentId)) {
            throw new BadRequestException("Seat " + dto.getSeatNumber() + " on bus " + dto.getBusNumber().trim()
                    + " is already booked for " + dto.getTravelDate());
        }
    }

    private BusBooking find(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id " + id));
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    private BusBooking toEntity(BusBooking e, BusBookingDTO d) {
        e.setPassengerName(d.getPassengerName().trim());
        e.setBusNumber(d.getBusNumber().trim().toUpperCase());
        e.setSource(d.getSource().trim());
        e.setDestination(d.getDestination().trim());
        e.setTravelDate(d.getTravelDate());
        e.setSeatNumber(d.getSeatNumber());
        e.setTicketFare(d.getTicketFare());
        return e;
    }

    private BusBookingDTO toDto(BusBooking e) {
        BusBookingDTO d = new BusBookingDTO();
        d.setBookingId(e.getBookingId());
        d.setPassengerName(e.getPassengerName());
        d.setBusNumber(e.getBusNumber());
        d.setSource(e.getSource());
        d.setDestination(e.getDestination());
        d.setTravelDate(e.getTravelDate());
        d.setSeatNumber(e.getSeatNumber());
        d.setTicketFare(e.getTicketFare());
        return d;
    }
}
