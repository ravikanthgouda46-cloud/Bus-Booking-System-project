# Bus Travel Booking Management System

Spring Boot 3 (Java 17) + Spring Data JPA + MySQL, with a Bootstrap 5 + Vanilla JS frontend.

## Run in Eclipse
1. Install MySQL and run `database/schema.sql` (creates `bus_booking_db` and the tables).
2. File > Import > Maven > Existing Maven Projects > select this folder.
3. Edit `src/main/resources/application.properties`: set your MySQL username and password.
4. Right-click project > Maven > Update Project (Alt+F5).
5. Right-click `BusBookingApplication.java` > Run As > Java Application.
   On the first start the app inserts the routes, buses and demo bookings (takes a few seconds).
6. Open http://localhost:8080

To skip demo bookings set `app.seed.demo-bookings=false`.

## How it works
Book tickets: enter source, destination and date > Search buses > Select seats > choose seats on the
50-seat sleeper layout (L1-L25 lower deck, U1-U25 upper deck) > enter passenger names > Book.
Manage bookings: table with Edit / Cancel and reports by route, date and passenger.

##screenshots
<img width="1905" height="912" alt="home-page" src="https://github.com/user-attachments/assets/75f9fd4f-cdd9-4277-9eff-12d83ca5cd86" />

<img width="1897" height="456" alt="bus-search" src="https://github.com/user-attachments/assets/950826c9-363c-434b-b664-068b10b3cdda" />

<img width="1906" height="920" alt="seat-selection" src="https://github.com/user-attachments/assets/4f4b8a8f-c45a-46c8-b474-86b9294ca42e" />

<img width="800" height="340" alt="ticket-booking" src="https://github.com/user-attachments/assets/ec5fda27-1ec7-4aa0-a8f6-e0bd3d5e5217" />

<img width="1917" height="912" alt="available-buses" src="https://github.com/user-attachments/assets/d7f2d76b-2dbb-47a6-ae55-ed4f45d4ca36" />

<img width="1897" height="905" alt="booking-reports" src="https://github.com/user-attachments/assets/a284717d-5cba-4ccd-b74f-3f5238782c69" />


## Endpoints
| Operation | Method | Path | Status |
|---|---|---|---|
| Add ticket | POST | /api/v1/bus-bookings | 201 |
| Add several tickets (all or nothing) | POST | /api/v1/bus-bookings/batch | 201 |
| List all | GET | /api/v1/bus-bookings | 200 |
| Get by id | GET | /api/v1/bus-bookings/{id} | 200 |
| Update | PUT | /api/v1/bus-bookings/{id} | 200 |
| Cancel | DELETE | /api/v1/bus-bookings/{id} | 204 |
| Route report | GET | /api/v1/bus-bookings/reports/route?source=&dest= | 200 |
| Date report | GET | /api/v1/bus-bookings/reports/date?travelDate=yyyy-MM-dd | 200 |
| Passenger report | GET | /api/v1/bus-bookings/reports/passenger?passengerName= | 200 |
| List routes | GET | /api/v1/routes | 200 |
| Search buses | GET | /api/v1/buses/search?source=&dest=&travelDate= | 200 |
| Seat map | GET | /api/v1/buses/{busNumber}/seats?travelDate= | 200 |

Errors return JSON `{timestamp, status, error, message, fieldErrors}` with 400 (validation, duplicate seat) or 404.
## Deploy Link
https://bus-travel-booking-management-system-production-20a8dea1.up.railway.app
## Seat prices
Upper deck = base fare, lower double = base + 100, lower single = base + 200.
