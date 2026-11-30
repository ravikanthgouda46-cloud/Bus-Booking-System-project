package com.busbooking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalTime;

/** A bus that runs one route every day at a fixed departure time. */
@Entity
@Table(name = "Buses")
public class Bus {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BusID")
    private Integer busId;
    @Column(name = "BusNumber", nullable = false, unique = true, length = 20)
    private String busNumber;
    @Column(name = "Operator", nullable = false, length = 60)
    private String operator;
    @Column(name = "BusType", nullable = false, length = 60)
    private String busType;
    @Column(name = "Source", nullable = false, length = 50)
    private String source;
    @Column(name = "Destination", nullable = false, length = 50)
    private String destination;
    @Column(name = "DepartureTime", nullable = false)
    private LocalTime departureTime;
    @Column(name = "DurationMinutes", nullable = false)
    private Integer durationMinutes;
    @Column(name = "BaseFare", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseFare;
    @Column(name = "Rating", nullable = false, precision = 2, scale = 1)
    private BigDecimal rating;
    @Column(name = "RatingCount", nullable = false)
    private Integer ratingCount;

    public Bus() {}

    public Integer getBusId() { return busId; }
    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String v) { busNumber = v; }
    public String getOperator() { return operator; }
    public void setOperator(String v) { operator = v; }
    public String getBusType() { return busType; }
    public void setBusType(String v) { busType = v; }
    public String getSource() { return source; }
    public void setSource(String v) { source = v; }
    public String getDestination() { return destination; }
    public void setDestination(String v) { destination = v; }
    public LocalTime getDepartureTime() { return departureTime; }
    public void setDepartureTime(LocalTime v) { departureTime = v; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer v) { durationMinutes = v; }
    public BigDecimal getBaseFare() { return baseFare; }
    public void setBaseFare(BigDecimal v) { baseFare = v; }
    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal v) { rating = v; }
    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer v) { ratingCount = v; }
}
