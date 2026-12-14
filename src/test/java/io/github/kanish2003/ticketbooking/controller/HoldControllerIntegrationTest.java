package io.github.kanish2003.ticketbooking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.kanish2003.ticketbooking.AbstractIntegrationTest;
import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.entity.User;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import io.github.kanish2003.ticketbooking.repository.EventRepository;
import io.github.kanish2003.ticketbooking.repository.UserRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class HoldControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID showId;
    private UUID seat1Id;
    private UUID seat2Id;
    private UUID user1Id;
    private UUID user2Id;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("TRUNCATE TABLE ticket, booking, payment, seat, hold, show, seat_arrangement, venue, event, users CASCADE");

        Instant now = Instant.now();
        user1Id = createUser("user1");
        user2Id = createUser("user2");

        UUID eventId = UUID.randomUUID();
        eventRepository.save(new Event(eventId, "Coldplay World Tour", "Live", EventStatus.UPCOMING, now));

        UUID cityId = jdbcTemplate.queryForObject("SELECT id FROM city WHERE name = 'Bengaluru'", UUID.class);
        UUID venueId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO venue (id, name, address_line1, city_id, postal_code) VALUES (?, ?, ?, ?, ?)",
                venueId, "Chinnaswamy Stadium", "MG Road", cityId, "560001"
        );
        UUID layoutId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO seat_arrangement (id, venue_id, blueprint) VALUES (?, ?, '{}'::jsonb)",
                layoutId, venueId
        );
        showId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO show (id, event_id, venue_id, seat_arrangement_id, starts_at) VALUES (?, ?, ?, ?, ?)",
                showId, eventId, venueId, layoutId, Timestamp.from(now.plusSeconds(3600))
        );

        seat1Id = createSeat(showId, "AA-1", 1500.00);
        seat2Id = createSeat(showId, "AA-2", 2000.00);
    }

    @Test
    void createGetAndReleaseHold_lifecycleWorks() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": ["%s", "%s"]
                                }
                                """.formatted(user1Id, showId, seat1Id, seat2Id)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalAmount").value(3500.00))
                .andExpect(jsonPath("$.seats.length()").value(2))
                .andReturn();

        JsonNode body = objectMapper.readTree(createResult.getResponse().getContentAsString());
        UUID holdId = UUID.fromString(body.get("id").asText());

        // Second user trying to hold the same seat gets 409 Conflict
        mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": ["%s"]
                                }
                                """.formatted(user2Id, showId, seat1Id)))
                .andExpect(status().isConflict());

        // GET hold returns 200
        mockMvc.perform(get("/api/v1/holds/{id}", holdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(holdId.toString()))
                .andExpect(jsonPath("$.seats.length()").value(2));

        // Release hold -> 204 No Content and seat becomes AVAILABLE again
        mockMvc.perform(delete("/api/v1/holds/{id}", holdId))
                .andExpect(status().isNoContent());

        // Now user2 can hold seat1
        mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": ["%s"]
                                }
                                """.formatted(user2Id, showId, seat1Id)))
                .andExpect(status().isCreated());
    }

    @Test
    void createHold_rejectsMoreThanSixSeats() throws Exception {
        List<String> sevenSeatIds = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            sevenSeatIds.add("\"" + UUID.randomUUID() + "\"");
        }
        mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": [%s]
                                }
                                """.formatted(user1Id, showId, String.join(",", sevenSeatIds))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.seatIds").exists());
    }

    @Test
    void createHold_underConcurrentContention_onlyOneUserWinsTheSeat() throws Exception {
        int contenders = 10;
        List<UUID> users = new ArrayList<>();
        for (int i = 0; i < contenders; i++) {
            users.add(createUser("racer" + i));
        }

        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        for (UUID uid : users) {
            futures.add(pool.submit(() -> {
                startGate.await();
                return mockMvc.perform(post("/api/v1/holds")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "userId": "%s",
                                          "showId": "%s",
                                          "seatIds": ["%s"]
                                        }
                                        """.formatted(uid, showId, seat1Id)))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }));
        }

        startGate.countDown();
        int createdCount = 0;
        int conflictCount = 0;
        for (Future<Integer> f : futures) {
            int statusCode = f.get();
            if (statusCode == 201) {
                createdCount++;
            } else if (statusCode == 409) {
                conflictCount++;
            }
        }
        pool.shutdown();

        assertThat(createdCount).isEqualTo(1);
        assertThat(conflictCount).isEqualTo(contenders - 1);
    }

    private UUID createUser(String handle) {
        UUID id = UUID.randomUUID();
        userRepository.save(new User(
                id,
                handle,
                handle + "@example.com",
                "+91" + Math.abs(id.hashCode() % 1_000_000_000),
                "$2a$10$dummyhash",
                Instant.now()
        ));
        return id;
    }

    private UUID createSeat(UUID showId, String externalId, double price) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO seat (id, show_id, external_id, section, price, status) VALUES (?, ?, ?, ?, ?, ?)",
                id, showId, externalId, "FRONT STALLS", price, "AVAILABLE"
        );
        return id;
    }
}
