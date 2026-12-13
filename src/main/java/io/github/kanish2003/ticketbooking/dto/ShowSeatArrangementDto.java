package io.github.kanish2003.ticketbooking.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowSeatArrangementDto {

    private UUID showId;
    private UUID venueId;
    private UUID seatArrangementId;
    private JsonNode blueprint;
    private List<SeatDto> seats;
}
