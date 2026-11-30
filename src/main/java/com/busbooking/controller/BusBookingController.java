package com.busbooking.controller;

import com.busbooking.dto.BatchBookingRequest;
import com.busbooking.dto.BusBookingDTO;
import com.busbooking.service.BusBookingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bus-bookings")
public class BusBookingController {

    private final BusBookingService service;

    public BusBookingController(BusBookingService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BusBookingDTO> add(@Valid @RequestBody BusBookingDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addTicket(dto));
    }

    @PostMapping("/batch")
    public ResponseEntity<List<BusBookingDTO>> addBatch(@Valid @RequestBody BatchBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addTickets(request.getTickets()));
    }

    @GetMapping
    public ResponseEntity<List<BusBookingDTO>> getAll() {
        return ResponseEntity.ok(service.getAllTickets());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BusBookingDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getTicketById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BusBookingDTO> update(@PathVariable Integer id, @Valid @RequestBody BusBookingDTO dto) {
        return ResponseEntity.ok(service.updateTicket(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Integer id) {
        service.cancelTicket(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- reports ----------------
    @GetMapping("/reports/route")
    public ResponseEntity<List<BusBookingDTO>> byRoute(@RequestParam String source, @RequestParam String dest) {
        return ResponseEntity.ok(service.getByRoute(source, dest));
    }

    @GetMapping("/reports/date")
    public ResponseEntity<List<BusBookingDTO>> byDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate) {
        return ResponseEntity.ok(service.getByDate(travelDate));
    }

    @GetMapping("/reports/passenger")
    public ResponseEntity<List<BusBookingDTO>> byPassenger(@RequestParam String passengerName) {
        return ResponseEntity.ok(service.getByPassenger(passengerName));
    }
}
