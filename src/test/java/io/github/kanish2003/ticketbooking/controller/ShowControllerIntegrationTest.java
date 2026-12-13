package io.github.kanish2003.ticketbooking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.kanish2003.ticketbooking.AbstractIntegrationTest;
import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import io.github.kanish2003.ticketbooking.repository.EventRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ShowControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM seat");
        jdbcTemplate.execute("DELETE FROM show");
        jdbcTemplate.execute("DELETE FROM seat_arrangement");
        jdbcTemplate.execute("DELETE FROM venue");
        eventRepository.deleteAll();
    }

    @Test
    void getShowsByEventId_returnsShowsSortedByStartsAtAscAndFiltersByCityAndDates() throws Exception {
        UUID eventId = UUID.randomUUID();
        Instant day1 = Instant.parse("2026-12-15T14:00:00Z");
        Instant day2 = Instant.parse("2026-12-18T14:00:00Z");
        Instant day3 = Instant.parse("2026-12-22T14:00:00Z");
        eventRepository.save(new Event(eventId, "Coldplay World Tour", "Live", EventStatus.UPCOMING, day1));

        UUID bengaluruVenue = createVenueAndLayout("Chinnaswamy Stadium", "Bengaluru");
        UUID mumbaiVenue = createVenueAndLayout("Wankhede Stadium", "Mumbai");

        UUID showDec18Mumbai = scheduleShow(eventId, mumbaiVenue, day2);
        UUID showDec15Bengaluru = scheduleShow(eventId, bengaluruVenue, day1);
        UUID showDec22Bengaluru = scheduleShow(eventId, bengaluruVenue, day3);

        mockMvc.perform(get("/api/v1/events/{id}/shows", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(showDec15Bengaluru.toString()))
                .andExpect(jsonPath("$.content[1].id").value(showDec18Mumbai.toString()))
                .andExpect(jsonPath("$.content[2].id").value(showDec22Bengaluru.toString()));

        mockMvc.perform(get("/api/v1/events/{id}/shows", eventId).param("city", "bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/v1/events/{id}/shows", eventId)
                        .param("city", "bengaluru")
                        .param("fromDate", "2026-12-15")
                        .param("toDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(showDec15Bengaluru.toString()));

        mockMvc.perform(get("/api/v1/events/{id}/shows", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getShowById_returns200_and404WhenMissing() throws Exception {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        eventRepository.save(new Event(eventId, "IPL Final 2026", "Cricket", EventStatus.UPCOMING, now));
        UUID venueId = createVenueAndLayout("Wankhede Stadium", "Mumbai");
        UUID showId = scheduleShow(eventId, venueId, now.plusSeconds(3600));

        mockMvc.perform(get("/api/v1/shows/{id}", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(showId.toString()))
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.venueId").value(venueId.toString()))
                .andExpect(jsonPath("$.seatArrangementId").isNotEmpty());

        mockMvc.perform(get("/api/v1/shows/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteShow_returns204_and404WhenMissing_and409WhenSeatsExist() throws Exception {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        eventRepository.save(new Event(eventId, "IPL Final 2026", "Cricket", EventStatus.UPCOMING, now));
        UUID venueId = createVenueAndLayout("Wankhede Stadium", "Mumbai");

        UUID deletableShow = scheduleShow(eventId, venueId, now.plusSeconds(3600));
        mockMvc.perform(delete("/api/v1/shows/{id}", deletableShow))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/shows/{id}", deletableShow))
                .andExpect(status().isNotFound());

        UUID showWithSeats = scheduleShow(eventId, venueId, now.plusSeconds(7200));
        jdbcTemplate.update(
                "INSERT INTO seat (id, show_id, external_id, section, price, status) VALUES (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), showWithSeats, "AA-1", "FRONT STALLS", 1499.00, "AVAILABLE"
        );

        mockMvc.perform(delete("/api/v1/shows/{id}", showWithSeats))
                .andExpect(status().isConflict());
    }

    private UUID createVenueAndLayout(String venueName, String cityName) {
        UUID cityId = jdbcTemplate.queryForObject(
                "SELECT id FROM city WHERE name = ?",
                UUID.class,
                cityName
        );
        UUID venueId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO venue (id, name, address_line1, city_id, postal_code) VALUES (?, ?, ?, ?, ?)",
                venueId, venueName, "Main Road", cityId, "560001"
        );
        UUID layoutId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO seat_arrangement (id, venue_id, blueprint) VALUES (?, ?, '{}'::jsonb)",
                layoutId, venueId
        );
        return venueId;
    }

    private UUID scheduleShow(UUID eventId, UUID venueId, Instant startsAt) {
        UUID layoutId = jdbcTemplate.queryForObject(
                "SELECT id FROM seat_arrangement WHERE venue_id = ? LIMIT 1",
                UUID.class,
                venueId
        );
        UUID showId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO show (id, event_id, venue_id, seat_arrangement_id, starts_at) VALUES (?, ?, ?, ?, ?)",
                showId, eventId, venueId, layoutId, Timestamp.from(startsAt)
        );
        return showId;
    }
}
