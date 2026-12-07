package com.example.TicketBooking.Config;

import com.example.TicketBooking.Model.Movie;
import com.example.TicketBooking.Model.ScreenType;
import com.example.TicketBooking.Repo.MovieRepo;
import com.example.TicketBooking.Service.BookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MovieRepo movieRepo;

    @Autowired
    private BookingService bookingService;

    @Override
    public void run(String... args) {
        try {
            // Automatically ensure the balance column exists in the users table in PostgreSQL
            jdbcTemplate.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS balance DOUBLE PRECISION DEFAULT 10000.0");
            jdbcTemplate.execute("UPDATE users SET balance = 10000.0 WHERE balance IS NULL");
            System.out.println(">>> Database Schema synchronized: 'balance' column verified on 'users' table.");
        } catch (Exception e) {
            System.err.println(">>> DatabaseInitializer notice: " + e.getMessage());
        }

        try {
            if (movieRepo.count() == 0) {
                LocalDateTime baseShow = LocalDateTime.now().plusDays(1).withHour(19).withMinute(30).withSecond(0).withNano(0);
                List<Movie> starterMovies = List.of(
                        Movie.builder()
                                .title("Inception")
                                .genre("Sci-Fi")
                                .language("English")
                                .durationMinutes(148)
                                .theatreName("PVR IMAX")
                                .theatreLocation("Forum Mall, Koramangala")
                                .screenType(ScreenType.IMAX_3D)
                                .showTime(baseShow)
                                .price(350.0)
                                .build(),
                        Movie.builder()
                                .title("Interstellar")
                                .genre("Adventure")
                                .language("English")
                                .durationMinutes(169)
                                .theatreName("INOX Laserplex")
                                .theatreLocation("Garuda Mall, MG Road")
                                .screenType(ScreenType.IMAX_3D)
                                .showTime(baseShow.plusHours(3))
                                .price(380.0)
                                .build(),
                        Movie.builder()
                                .title("The Dark Knight")
                                .genre("Action")
                                .language("English")
                                .durationMinutes(152)
                                .theatreName("Cinepolis 4DX")
                                .theatreLocation("Orion Mall, Rajajinagar")
                                .screenType(ScreenType.FOUR_DX)
                                .showTime(baseShow.plusDays(1))
                                .price(420.0)
                                .build(),
                        Movie.builder()
                                .title("Dangal")
                                .genre("Biography")
                                .language("Hindi")
                                .durationMinutes(161)
                                .theatreName("PVR Gold Class")
                                .theatreLocation("Phoenix Marketcity, Whitefield")
                                .screenType(ScreenType.STANDARD_2D)
                                .showTime(baseShow.plusDays(1).plusHours(2))
                                .price(260.0)
                                .build(),
                        Movie.builder()
                                .title("Avatar: The Way of Water")
                                .genre("Sci-Fi")
                                .language("English")
                                .durationMinutes(192)
                                .theatreName("IMAX Phoenix")
                                .theatreLocation("Mantri Square, Malleshwaram")
                                .screenType(ScreenType.IMAX_3D)
                                .showTime(baseShow.plusDays(2))
                                .price(400.0)
                                .build(),
                        Movie.builder()
                                .title("Oppenheimer")
                                .genre("Drama")
                                .language("English")
                                .durationMinutes(180)
                                .theatreName("PVR Director's Cut")
                                .theatreLocation("UB City, Vittal Mallya Road")
                                .screenType(ScreenType.STANDARD_2D)
                                .showTime(baseShow.plusDays(2).plusHours(3))
                                .price(320.0)
                                .build()
                );
                movieRepo.saveAll(starterMovies);
                System.out.println(">>> Seeded " + starterMovies.size() + " starter movies into 'movies' table.");
            }
        } catch (Exception e) {
            System.err.println(">>> Movie seed notice: " + e.getMessage());
        }

        try {
            // Remove any duplicate seats created by earlier concurrent lazy-seeding, keeping booked rows if any
            jdbcTemplate.execute(
                    "DELETE FROM seats a USING seats b " +
                    "WHERE a.movie_id = b.movie_id " +
                    "AND a.row_char = b.row_char " +
                    "AND a.seat_number = b.seat_number " +
                    "AND ((COALESCE(a.is_booked, false) = false AND COALESCE(b.is_booked, false) = true) " +
                    "OR (COALESCE(a.is_booked, false) = COALESCE(b.is_booked, false) AND a.id > b.id))"
            );
            jdbcTemplate.execute(
                    "CREATE UNIQUE INDEX IF NOT EXISTS uq_seats_movie_row_num ON seats (movie_id, row_char, seat_number)"
            );
            movieRepo.findAll().forEach(movie -> bookingService.ensureSeatsExistForMovie(movie.getId()));
            System.out.println(">>> Seat uniqueness constraint and initial movie seats verified.");
        } catch (Exception e) {
            System.err.println(">>> Seat schema/seed notice: " + e.getMessage());
        }
    }
}
