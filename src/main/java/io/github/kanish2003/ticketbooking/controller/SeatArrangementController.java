package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.ShowSeatArrangementDto;
import io.github.kanish2003.ticketbooking.service.SeatArrangementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shows")
@RequiredArgsConstructor
@Tag(name = "Seat Arrangements", description = "Show seat layout blueprint and live seat availability")
public class SeatArrangementController {

    private final SeatArrangementService seatArrangementService;

    @GetMapping("/{showId}/seat-arrangement")
    @Operation(
            summary = "Get seat arrangement and live seats for a show",
            description = "Returns the venue layout blueprint JSON along with the live list of seats (price, section, and availability status) for the selected show."
    )
    public ResponseEntity<ShowSeatArrangementDto> getSeatArrangementForShow(@PathVariable UUID showId) {
        return ResponseEntity.ok(seatArrangementService.getSeatArrangementForShow(showId));
    }
}
