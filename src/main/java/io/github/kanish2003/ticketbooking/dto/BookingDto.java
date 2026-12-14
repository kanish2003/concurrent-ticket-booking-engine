package io.github.kanish2003.ticketbooking.dto;

import io.github.kanish2003.ticketbooking.enums.BookingStatus;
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
public class BookingDto {

    private UUID id;
    private String reference;
    private UUID userId;
    private UUID holdId;
    private UUID showId;
    private UUID paymentId;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private Instant createdAt;
    private List<TicketDto> tickets;
}
