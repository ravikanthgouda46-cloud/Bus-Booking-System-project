package com.busbooking;

import com.busbooking.entity.Bus;
import com.busbooking.entity.Route;
import com.busbooking.repository.BusInfoRepository;
import com.busbooking.repository.RouteRepository;
import com.busbooking.util.SeatLayout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/** Fills Routes, Buses and (optionally) demo bookings the first time the app starts. */
@Component
public class DataSeeder implements CommandLineRunner {

    // source, destination, approximate road distance in km
    private static final String[][] ROUTES = {
        {"Bagalkot","Bengaluru","510"},{"Bagalkot","Belagavi","175"},{"Bagalkot","Hubballi","105"},
        {"Bagalkot","Vijayapura","85"},{"Bagalkot","Dharwad","130"},{"Bengaluru","Bagalkot","510"},
        {"Belagavi","Bagalkot","175"},{"Hubballi","Bagalkot","105"},{"Vijayapura","Bagalkot","85"},
        {"Bagalkot","Mysuru","590"},
        {"Bengaluru","Mysuru","150"},{"Bengaluru","Mangaluru","350"},{"Bengaluru","Belagavi","510"},
        {"Bengaluru","Hubballi","410"},{"Bengaluru","Dharwad","425"},{"Bengaluru","Davanagere","265"},
        {"Bengaluru","Shivamogga","270"},{"Bengaluru","Hassan","185"},{"Bengaluru","Tumakuru","70"},
        {"Bengaluru","Chikkamagaluru","245"},{"Mysuru","Mandya","45"},{"Mysuru","Hassan","120"},
        {"Mysuru","Chamarajanagara","60"},{"Mangaluru","Udupi","60"},{"Mangaluru","Shivamogga","215"},
        {"Mangaluru","Bengaluru","350"},{"Hubballi","Belagavi","100"},{"Hubballi","Vijayapura","210"},
        {"Hubballi","Ballari","190"},{"Belagavi","Vijayapura","200"},{"Belagavi","Bagalkot","175"},
        {"Belagavi","Bengaluru","510"},{"Shivamogga","Davanagere","100"},{"Shivamogga","Chikkamagaluru","110"},
        {"Hassan","Mangaluru","175"},{"Tumakuru","Bengaluru","70"},{"Kalaburagi","Bidar","120"},
        {"Kalaburagi","Raichur","165"},{"Ballari","Hospet","65"},{"Udupi","Karwar","160"},
        // extra routes used in the screenshots
        {"Hubballi","Moodabidri","300"},{"Vijayapura","Mangaluru","600"}
    };
    private static final String[] OPERATORS = {"Ganesh Tourists","VRL Travels","KSRTC Karnataka","Reshma Tourists","Sugama Tourists"};
    private static final String[] TYPES = {"NON-AC Sleeper (2 + 1)","AC Sleeper (2 + 1)","NON-AC Seater/Sleeper (2 + 1)","Ashok Leyland NON-AC Sleeper (2 + 1)"};
    private static final String[] NAMES = {"Arjun Mehta","Priya Nair","Rahul Sharma","Sneha Reddy","Kiran Patil","Divya Hegde","Manjunath Gowda","Anita Kulkarni","Suresh Naik","Pooja Shetty","Vikas Desai","Lakshmi Bhat"};

    private final RouteRepository routeRepo;
    private final BusInfoRepository busRepo;
    private final JdbcTemplate jdbc;

    @Value("${app.seed.demo-bookings:true}")
    private boolean demoBookings;

    public DataSeeder(RouteRepository routeRepo, BusInfoRepository busRepo, JdbcTemplate jdbc) {
        this.routeRepo = routeRepo;
        this.busRepo = busRepo;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        if (routeRepo.count() == 0) {
            Set<String> seen = new HashSet<>();
            List<Route> list = new ArrayList<>();
            for (String[] r : ROUTES) {
                if (seen.add((r[0] + ">" + r[1]).toLowerCase())) list.add(new Route(r[0], r[1], Integer.parseInt(r[2])));
            }
            routeRepo.saveAll(list);
        }
        if (busRepo.count() > 0) return;

        Random rnd = new Random(42);
        Set<String> used = new HashSet<>();
        List<Bus> buses = new ArrayList<>();
        for (Route r : routeRepo.findAll()) {
            int km = r.getDistanceKm();
            boolean night = km >= 250;
            int count = night ? 4 : 3;
            int start = night ? 20 * 60 : 6 * 60;
            int span = night ? 230 : 13 * 60;
            for (int k = 0; k < count; k++) {
                Bus b = new Bus();
                b.setOperator(OPERATORS[rnd.nextInt(OPERATORS.length)]);
                b.setBusType(TYPES[rnd.nextInt(TYPES.length)]);
                b.setSource(r.getSource());
                b.setDestination(r.getDestination());
                int dep = (start + k * (span / count) + rnd.nextInt(span / count)) / 5 * 5;
                b.setDepartureTime(LocalTime.of(dep / 60, dep % 60));
                b.setDurationMinutes(((int) (km / 52.0 * 60) + rnd.nextInt(30)) / 5 * 5);
                int fare = Math.max(150, Math.round(km * 1.9f / 10) * 10) + (b.getBusType().startsWith("AC") ? 150 : 0);
                b.setBaseFare(BigDecimal.valueOf(fare).setScale(2));
                b.setRating(BigDecimal.valueOf(38 + rnd.nextInt(8), 1));
                b.setRatingCount(15 + rnd.nextInt(110));
                String number;
                do {
                    number = String.format("KA%02d-%c%c%04d", 1 + rnd.nextInt(70),
                            'A' + rnd.nextInt(26), 'A' + rnd.nextInt(26), 1000 + rnd.nextInt(9000));
                } while (!used.add(number));
                b.setBusNumber(number);
                buses.add(b);
            }
        }
        busRepo.saveAll(buses);

        if (!demoBookings) return;
        List<Object[]> rows = new ArrayList<>();
        for (Bus b : buses) {
            for (int d = 0; d < 4; d++) {
                LocalDate date = LocalDate.now().plusDays(d);
                Set<Integer> seats = new HashSet<>();
                int n = 4 + rnd.nextInt(13);
                while (seats.size() < n) seats.add(1 + rnd.nextInt(SeatLayout.TOTAL));
                for (int s : seats) {
                    rows.add(new Object[]{NAMES[rnd.nextInt(NAMES.length)], b.getBusNumber(), b.getSource(),
                            b.getDestination(), java.sql.Date.valueOf(date), s, SeatLayout.fare(b.getBaseFare(), s)});
                }
            }
        }
        jdbc.batchUpdate("INSERT INTO BusBookings (PassengerName, BusNumber, Source, Destination, TravelDate, SeatNumber, TicketFare) VALUES (?,?,?,?,?,?,?)", rows);
    }
}
