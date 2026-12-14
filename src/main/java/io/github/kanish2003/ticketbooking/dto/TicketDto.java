package io.github.kanish2003.ticketbooking.dto;

import io.github.kanish2003.ticketbooking.enums.TicketStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TicketDto {

    private UUID id;
    private UUID bookingId;
    private UUID eventId;
    private UUID showId;
    private UUID seatId;
    private BigDecimal pricePaid;
    private TicketStatus status;
    private Instant createdAt;
}
