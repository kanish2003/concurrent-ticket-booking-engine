package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.SeatArrangementDto;
import io.github.kanish2003.ticketbooking.dto.ShowSeatArrangementDto;
import io.github.kanish2003.ticketbooking.service.SeatArrangementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Seat Arrangements", description = "Venue layout blueprint creation and live show seat availability")
public class SeatArrangementController {

    private final SeatArrangementService seatArrangementService;

    @PostMapping("/venues/{venueId}/seat-arrangements")
    @Operation(
            summary = "Create seat arrangement for a venue (admin)",
            description = "Saves a normalized geometry JSON blueprint for the given venue."
    )
    public ResponseEntity<SeatArrangementDto> createSeatArrangement(
            @PathVariable UUID venueId,
            @Valid @RequestBody SeatArrangementDto request
    ) {
        SeatArrangementDto created = seatArrangementService.createSeatArrangement(venueId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/shows/{showId}/seat-arrangement")
    @Operation(
            summary = "Get seat arrangement and live seats for a show",
            description = "Returns the venue layout blueprint JSON along with the live list of seats (price, section, and availability status) for the selected show."
    )
    public ResponseEntity<ShowSeatArrangementDto> getSeatArrangementForShow(@PathVariable UUID showId) {
        return ResponseEntity.ok(seatArrangementService.getSeatArrangementForShow(showId));
    }
}
