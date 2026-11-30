package com.busbooking.repository;

import com.busbooking.entity.Bus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BusInfoRepository extends JpaRepository<Bus, Integer> {
    List<Bus> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
    Optional<Bus> findByBusNumberIgnoreCase(String busNumber);
}
