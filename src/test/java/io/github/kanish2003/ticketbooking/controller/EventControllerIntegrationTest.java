package io.github.kanish2003.ticketbooking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;

import io.github.kanish2003.ticketbooking.AbstractIntegrationTest;
import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import io.github.kanish2003.ticketbooking.repository.EventRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class EventControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM show");
        jdbcTemplate.execute("DELETE FROM seat_arrangement");
        jdbcTemplate.execute("DELETE FROM venue");
        eventRepository.deleteAll();
    }

    @Test
    void getEvents_returnsEmptyPage_whenNoEventsExist() throws Exception {
        mockMvc.perform(get("/api/v1/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void getEvents_returnsPaginatedEventsSortedByCreatedAtDesc() throws Exception {
        Instant older = Instant.parse("2026-12-01T10:00:00Z");
        Instant newer = Instant.parse("2026-12-02T10:00:00Z");
        eventRepository.save(new Event(UUID.randomUUID(), "IPL Final 2026", "Cricket final", EventStatus.UPCOMING, older));
        eventRepository.save(new Event(UUID.randomUUID(), "Coldplay World Tour", "Live concert", EventStatus.LIVE, newer));

        mockMvc.perform(get("/api/v1/events").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Coldplay World Tour"))
                .andExpect(jsonPath("$.content[0].status").value("LIVE"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    void getEvents_filtersByStatus() throws Exception {
        Instant now = Instant.now();
        eventRepository.save(new Event(UUID.randomUUID(), "Coldplay World Tour", "Live concert", EventStatus.UPCOMING, now));
        eventRepository.save(new Event(UUID.randomUUID(), "IPL Final 2026", "Cricket final", EventStatus.LIVE, now));
        eventRepository.save(new Event(UUID.randomUUID(), "Past Concert", "Ended", EventStatus.DONE, now));

        mockMvc.perform(get("/api/v1/events").param("status", "LIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("IPL Final 2026"))
                .andExpect(jsonPath("$.content[0].status").value("LIVE"));
    }

    @Test
    void getEvents_filtersByLocationAcrossMultipleShowsWithoutDuplicates() throws Exception {
        Instant now = Instant.now();
        UUID coldplayId = UUID.randomUUID();
        UUID mumbaiOnlyEventId = UUID.randomUUID();
        eventRepository.save(new Event(coldplayId, "Coldplay World Tour", "Multi-city tour", EventStatus.UPCOMING, now));
        eventRepository.save(new Event(mumbaiOnlyEventId, "Mumbai Jazz Night", "Local jazz", EventStatus.UPCOMING, now));

        UUID bengaluruVenue = createVenueAndLayout("Chinnaswamy Stadium", "Bengaluru");
        UUID mumbaiVenue = createVenueAndLayout("Wankhede Stadium", "Mumbai");

        // Coldplay has 2 shows in Bengaluru + 1 show in Mumbai -> must appear ONCE when searching Bengaluru
        scheduleShow(coldplayId, bengaluruVenue, now.plusSeconds(3600));
        scheduleShow(coldplayId, bengaluruVenue, now.plusSeconds(7200));
        scheduleShow(coldplayId, mumbaiVenue, now.plusSeconds(10800));

        // Mumbai Jazz Night only has a show in Mumbai
        scheduleShow(mumbaiOnlyEventId, mumbaiVenue, now.plusSeconds(3600));

        mockMvc.perform(get("/api/v1/events")
                        .param("location", "bengaluru")
                        .param("status", "UPCOMING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Coldplay World Tour"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createEvent_returns201AndDefaultsStatusToUpcoming() throws Exception {
        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Arijit Singh Live",
                                  "description": "Arena concert"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Arijit Singh Live"))
                .andExpect(jsonPath("$.status").value("UPCOMING"));
    }

    @Test
    void createEvent_returns400_whenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void getEventById_returns200_and404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        eventRepository.save(new Event(id, "Coldplay World Tour", "Live concert", EventStatus.UPCOMING, Instant.now()));

        mockMvc.perform(get("/api/v1/events/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Coldplay World Tour"));

        mockMvc.perform(get("/api/v1/events/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteEvent_returns204_and404WhenMissing_and409WhenShowsExist() throws Exception {
        UUID deletableId = UUID.randomUUID();
        eventRepository.save(new Event(deletableId, "Solo Event", null, EventStatus.UPCOMING, Instant.now()));

        mockMvc.perform(delete("/api/v1/events/{id}", deletableId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/events/{id}", deletableId))
                .andExpect(status().isNotFound());

        UUID eventWithShowId = UUID.randomUUID();
        eventRepository.save(new Event(eventWithShowId, "Event With Show", null, EventStatus.UPCOMING, Instant.now()));
        UUID venueId = createVenueAndLayout("Wankhede Stadium", "Mumbai");
        scheduleShow(eventWithShowId, venueId, Instant.now().plusSeconds(3600));

        mockMvc.perform(delete("/api/v1/events/{id}", eventWithShowId))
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

    private void scheduleShow(UUID eventId, UUID venueId, Instant startsAt) {
        UUID layoutId = jdbcTemplate.queryForObject(
                "SELECT id FROM seat_arrangement WHERE venue_id = ? LIMIT 1",
                UUID.class,
                venueId
        );
        jdbcTemplate.update(
                "INSERT INTO show (id, event_id, venue_id, seat_arrangement_id, starts_at) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), eventId, venueId, layoutId, java.sql.Timestamp.from(startsAt)
        );
    }
}
