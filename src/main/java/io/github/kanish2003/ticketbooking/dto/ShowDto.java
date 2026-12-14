package io.github.kanish2003.ticketbooking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UUID id;

    @NotNull(message = "eventId must not be null")
    private UUID eventId;

    @NotNull(message = "venueId must not be null")
    private UUID venueId;

    @NotNull(message = "seatArrangementId must not be null")
    private UUID seatArrangementId;

    @NotNull(message = "startsAt must not be null")
    private Instant startsAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant createdAt;

    /** Optional initial seat inventory to provision when creating a show. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<SeatDto> seats;
}
