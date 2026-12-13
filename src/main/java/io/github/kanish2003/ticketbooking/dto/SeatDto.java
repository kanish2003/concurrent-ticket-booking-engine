package io.github.kanish2003.ticketbooking.dto;

import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeatDto {

    private UUID id;
    private String externalId;
    private String section;
    private BigDecimal price;
    private SeatStatus status;
}
