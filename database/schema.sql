-- =====================================================================
--  Bus Travel Booking Management System - MySQL schema
--  Run once in MySQL Workbench / CLI:  source schema.sql;
--  Routes, Buses and demo bookings are inserted automatically by the
--  Spring Boot app (DataSeeder) the first time it starts.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS bus_booking_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bus_booking_db;

-- Spec table
CREATE TABLE IF NOT EXISTS BusBookings (
    BookingID      INT            NOT NULL AUTO_INCREMENT,
    PassengerName  VARCHAR(100)   NOT NULL,
    BusNumber      VARCHAR(20)    NOT NULL,
    Source         VARCHAR(50)    NOT NULL,
    Destination    VARCHAR(50)    NOT NULL,
    TravelDate     DATE           NOT NULL,
    SeatNumber     INT            NOT NULL,
    TicketFare     DECIMAL(10,2)  NOT NULL,
    PRIMARY KEY (BookingID),
    CONSTRAINT chk_seat_range CHECK (SeatNumber BETWEEN 1 AND 50),
    CONSTRAINT chk_route      CHECK (Source <> Destination),
    CONSTRAINT uq_bus_date_seat UNIQUE (BusNumber, TravelDate, SeatNumber)
);

-- City pairs that can be searched
CREATE TABLE IF NOT EXISTS Routes (
    RouteID      INT          NOT NULL AUTO_INCREMENT,
    Source       VARCHAR(50)  NOT NULL,
    Destination  VARCHAR(50)  NOT NULL,
    DistanceKm   INT          NOT NULL,
    PRIMARY KEY (RouteID),
    CONSTRAINT uq_route UNIQUE (Source, Destination)
);

-- Buses that run a route every day
CREATE TABLE IF NOT EXISTS Buses (
    BusID           INT            NOT NULL AUTO_INCREMENT,
    BusNumber       VARCHAR(20)    NOT NULL,
    Operator        VARCHAR(60)    NOT NULL,
    BusType         VARCHAR(60)    NOT NULL,
    Source          VARCHAR(50)    NOT NULL,
    Destination     VARCHAR(50)    NOT NULL,
    DepartureTime   TIME           NOT NULL,
    DurationMinutes INT            NOT NULL,
    BaseFare        DECIMAL(10,2)  NOT NULL,
    Rating          DECIMAL(2,1)   NOT NULL,
    RatingCount     INT            NOT NULL,
    PRIMARY KEY (BusID),
    CONSTRAINT uq_bus_number UNIQUE (BusNumber)
);

-- Handy checks after the app has started once
-- SELECT COUNT(*) FROM Routes;  SELECT COUNT(*) FROM Buses;  SELECT * FROM BusBookings LIMIT 20;
