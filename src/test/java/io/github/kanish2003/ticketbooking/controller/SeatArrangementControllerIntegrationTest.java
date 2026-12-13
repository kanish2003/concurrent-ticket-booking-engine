package io.github.kanish2003.ticketbooking.controller;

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
class SeatArrangementControllerIntegrationTest extends AbstractIntegrationTest {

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
    void getSeatArrangementForShow_returnsBlueprintAndLiveSeats() throws Exception {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        eventRepository.save(new Event(eventId, "Coldplay World Tour", "Live", EventStatus.UPCOMING, now));

        UUID cityId = jdbcTemplate.queryForObject("SELECT id FROM city WHERE name = 'Bengaluru'", UUID.class);
        UUID venueId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO venue (id, name, address_line1, city_id, postal_code) VALUES (?, ?, ?, ?, ?)",
                venueId, "Chinnaswamy Stadium", "MG Road", cityId, "560001"
        );

        UUID layoutId = UUID.randomUUID();
        String blueprintJson = """
                {
                  "version": 1,
                  "canvas": { "width": 1000, "height": 800 },
                  "seats": [
                    { "externalId": "AA-1", "shape": "RECT", "x": 100, "y": 200 },
                    { "externalId": "AA-2", "shape": "RECT", "x": 140, "y": 200 }
                  ]
                }
                """;
        jdbcTemplate.update(
                "INSERT INTO seat_arrangement (id, venue_id, blueprint) VALUES (?, ?, ?::jsonb)",
                layoutId, venueId, blueprintJson
        );

        UUID showId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO show (id, event_id, venue_id, seat_arrangement_id, starts_at) VALUES (?, ?, ?, ?, ?)",
                showId, eventId, venueId, layoutId, Timestamp.from(now.plusSeconds(3600))
        );

        jdbcTemplate.update(
                "INSERT INTO seat (id, show_id, external_id, section, price, status) VALUES (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), showId, "AA-2", "FRONT STALLS", 1499.00, "BOOKED"
        );
        jdbcTemplate.update(
                "INSERT INTO seat (id, show_id, external_id, section, price, status) VALUES (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), showId, "AA-1", "FRONT STALLS", 1499.00, "AVAILABLE"
        );

        mockMvc.perform(get("/api/v1/shows/{showId}/seat-arrangement", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.showId").value(showId.toString()))
                .andExpect(jsonPath("$.venueId").value(venueId.toString()))
                .andExpect(jsonPath("$.seatArrangementId").value(layoutId.toString()))
                .andExpect(jsonPath("$.blueprint.version").value(1))
                .andExpect(jsonPath("$.blueprint.canvas.width").value(1000))
                .andExpect(jsonPath("$.seats.length()").value(2))
                .andExpect(jsonPath("$.seats[0].externalId").value("AA-1"))
                .andExpect(jsonPath("$.seats[0].price").value(1499.00))
                .andExpect(jsonPath("$.seats[0].status").value("AVAILABLE"))
                .andExpect(jsonPath("$.seats[1].externalId").value("AA-2"))
                .andExpect(jsonPath("$.seats[1].status").value("BOOKED"));
    }

    @Test
    void getSeatArrangementForShow_returns404_whenShowNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/shows/{showId}/seat-arrangement", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
