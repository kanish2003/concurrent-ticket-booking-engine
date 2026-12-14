package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.dto.ShowDto;
import io.github.kanish2003.ticketbooking.service.ShowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Shows", description = "Show discovery and management endpoints")
public class ShowController {

    private final ShowService showService;

    @PostMapping("/shows")
    @Operation(
            summary = "Create a show (admin)",
            description = "Schedules a show for an event at a venue using one of that venue's seat arrangements, optionally provisioning its initial seat inventory."
    )
    public ResponseEntity<ShowDto> createShow(@Valid @RequestBody ShowDto request) {
        ShowDto created = showService.createShow(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/events/{id}/shows")
    @Operation(
            summary = "List shows for an event",
            description = "Returns a paginated list of shows for the given event sorted by startsAt ASC, optionally filtered by city and date range (fromDate/toDate in YYYY-MM-DD UTC)."
    )
    public ResponseEntity<PageResponse<ShowDto>> getShowsByEventId(
            @PathVariable UUID id,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(showService.getShowsByEventId(id, city, fromDate, toDate, page, size));
    }

    @GetMapping("/shows/{id}")
    @Operation(
            summary = "Get show by ID",
            description = "Returns details of a single show (including venueId and seatArrangementId for seat selection)."
    )
    public ResponseEntity<ShowDto> getShowById(@PathVariable UUID id) {
        return ResponseEntity.ok(showService.getShowById(id));
    }

    @DeleteMapping("/shows/{id}")
    @Operation(summary = "Delete show", description = "Deletes a show by ID. Fails with 409 if the show has seats, holds, or bookings.")
    public ResponseEntity<Void> deleteShow(@PathVariable UUID id) {
        showService.deleteShow(id);
        return ResponseEntity.noContent().build();
    }
}
