package com.busbooking.controller;

import com.busbooking.model.BusSearchResultDTO;
import com.busbooking.model.RouteDTO;
import com.busbooking.model.SeatMapDTO;
import com.busbooking.service.BusSearchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class BusSearchController {

    private final BusSearchService service;

    public BusSearchController(BusSearchService service) {
        this.service = service;
    }

    @GetMapping("/routes")
    public List<RouteDTO> routes() {
        return service.getRoutes();
    }

    @GetMapping("/buses/search")
    public List<BusSearchResultDTO> search(@RequestParam String source, @RequestParam String dest,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate) {
        return service.search(source, dest, travelDate);
    }

    @GetMapping("/buses/{busNumber}/seats")
    public SeatMapDTO seats(@PathVariable String busNumber,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate) {
        return service.seatMap(busNumber, travelDate);
    }
}
