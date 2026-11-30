package com.busbooking.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "Routes", uniqueConstraints = @UniqueConstraint(name = "uq_route", columnNames = {"Source", "Destination"}))
public class Route {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RouteID")
    private Integer routeId;
    @Column(name = "Source", nullable = false, length = 50)
    private String source;
    @Column(name = "Destination", nullable = false, length = 50)
    private String destination;
    @Column(name = "DistanceKm", nullable = false)
    private Integer distanceKm;

    public Route() {}
    public Route(String source, String destination, Integer distanceKm) {
        this.source = source; this.destination = destination; this.distanceKm = distanceKm;
    }
    public Integer getRouteId() { return routeId; }
    public String getSource() { return source; }
    public String getDestination() { return destination; }
    public Integer getDistanceKm() { return distanceKm; }
}
