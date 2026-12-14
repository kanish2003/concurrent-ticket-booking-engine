package io.github.kanish2003.ticketbooking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HoldDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UUID id;

    @NotNull(message = "userId must not be null")
    private UUID userId;

    @NotNull(message = "showId must not be null")
    private UUID showId;

    @NotEmpty(message = "seatIds must contain at least 1 seat")
    @Size(min = 1, max = 6, message = "A hold must contain between 1 and 6 seats")
    private List<@NotNull UUID> seatIds;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private HoldStatus status;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal totalAmount;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant expiresAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant createdAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<SeatDto> seats;
}
