package io.github.kanish2003.ticketbooking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.kanish2003.ticketbooking.AbstractIntegrationTest;
import io.github.kanish2003.ticketbooking.service.HoldExpirySweeper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class BookingFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private HoldExpirySweeper holdExpirySweeper;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM ticket");
        jdbcTemplate.execute("DELETE FROM booking");
        jdbcTemplate.execute("DELETE FROM payment");
        jdbcTemplate.execute("DELETE FROM seat");
        jdbcTemplate.execute("DELETE FROM hold");
        jdbcTemplate.execute("DELETE FROM show");
        jdbcTemplate.execute("DELETE FROM seat_arrangement");
        jdbcTemplate.execute("DELETE FROM venue");
        jdbcTemplate.execute("DELETE FROM event");
        jdbcTemplate.execute("DELETE FROM users");
    }

    @Test
    void fullEndToEndBookingAndCancellationFlow_viaHttpApisOnly() throws Exception {
        // 1. Fetch seeded countries & cities
        MvcResult citiesRes = mockMvc.perform(get("/api/v1/cities"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cities = objectMapper.readTree(citiesRes.getResponse().getContentAsString());
        String bengaluruCityId = null;
        for (JsonNode c : cities) {
            if ("Bengaluru".equals(c.get("name").asText())) {
                bengaluruCityId = c.get("id").asText();
                break;
            }
        }
        assertThat(bengaluruCityId).isNotNull();

        // 2. Register user (password must not leak in response)
        String userId = extractId(mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "kanish",
                                  "email": "kanish@example.com",
                                  "mobile": "+919876543210",
                                  "password": "super-secret-password"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn());

        // 3. Create venue + seat arrangement
        String venueId = extractId(mockMvc.perform(post("/api/v1/venues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Chinnaswamy Stadium",
                                  "addressLine1": "MG Road",
                                  "cityId": "%s",
                                  "postalCode": "560001"
                                }
                                """.formatted(bengaluruCityId)))
                .andExpect(status().isCreated())
                .andReturn());

        String layoutId = extractId(mockMvc.perform(post("/api/v1/venues/{venueId}/seat-arrangements", venueId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "blueprint": {
                                    "version": 1,
                                    "canvas": { "width": 1000, "height": 800 },
                                    "seats": [{ "externalId": "AA-1", "shape": "RECT", "x": 100, "y": 200 }]
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn());

        // 4. Create event + PATCH status to LIVE
        String eventId = extractId(mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Coldplay World Tour",
                                  "description": "Live in Bengaluru"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn());

        mockMvc.perform(patch("/api/v1/events/{id}", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "LIVE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LIVE"));

        // 5. Create show with initial seat inventory
        String showId = extractId(mockMvc.perform(post("/api/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId": "%s",
                                  "venueId": "%s",
                                  "seatArrangementId": "%s",
                                  "startsAt": "%s",
                                  "seats": [
                                    { "externalId": "AA-1", "section": "FRONT STALLS", "price": 1999.00 }
                                  ]
                                }
                                """.formatted(eventId, venueId, layoutId, Instant.now().plusSeconds(86400))))
                .andExpect(status().isCreated())
                .andReturn());

        // 6. Fetch seat arrangement + live seat ID
        MvcResult seatArrRes = mockMvc.perform(get("/api/v1/shows/{showId}/seat-arrangement", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats.length()").value(1))
                .andReturn();
        String seatId = objectMapper.readTree(seatArrRes.getResponse().getContentAsString())
                .get("seats").get(0).get("id").asText();

        // 7. Create hold
        String holdId = extractId(mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": ["%s"]
                                }
                                """.formatted(userId, showId, seatId)))
                .andExpect(status().isCreated())
                .andReturn());

        // 8. Initiate payment + SUCCEEDED callback (and verify idempotent replay)
        String paymentId = extractId(mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "holdId": "%s",
                                  "paymentMethod": "UPI"
                                }
                                """.formatted(holdId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn());

        MvcResult cbRes = mockMvc.perform(post("/api/v1/payments/{id}/callback", paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SUCCEEDED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.bookingId").isNotEmpty())
                .andReturn();
        String bookingId = objectMapper.readTree(cbRes.getResponse().getContentAsString()).get("bookingId").asText();

        // Duplicate callback is idempotent and returns same bookingId
        mockMvc.perform(post("/api/v1/payments/{id}/callback", paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "SUCCEEDED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId));

        // 9. Verify booking, user bookings, and tickets endpoints
        mockMvc.perform(get("/api/v1/bookings/{id}", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.tickets.length()").value(1));

        mockMvc.perform(get("/api/v1/users/{userId}/bookings", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/bookings/{id}/tickets", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        // 10. Cancel booking -> releases seat back to AVAILABLE and refunds payment
        mockMvc.perform(post("/api/v1/bookings/{id}/cancel", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.tickets[0].status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/payments/{id}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        mockMvc.perform(get("/api/v1/shows/{showId}/seat-arrangement", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats[0].status").value("AVAILABLE"));

        // 11. Verify HoldExpirySweeper releases expired holds
        String hold2Id = extractId(mockMvc.perform(post("/api/v1/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "showId": "%s",
                                  "seatIds": ["%s"]
                                }
                                """.formatted(userId, showId, seatId)))
                .andExpect(status().isCreated())
                .andReturn());

        jdbcTemplate.update(
                "UPDATE hold SET expires_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(60)),
                UUID.fromString(hold2Id)
        );
        int expired = holdExpirySweeper.expireStaleHolds();
        assertThat(expired).isEqualTo(1);

        mockMvc.perform(get("/api/v1/shows/{showId}/seat-arrangement", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats[0].status").value("AVAILABLE"));
    }

    private String extractId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}
