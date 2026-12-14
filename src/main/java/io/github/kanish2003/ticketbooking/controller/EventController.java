package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.EventDto;
import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import io.github.kanish2003.ticketbooking.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Tag(name = "Events", description = "Event discovery and management endpoints")
public class EventController {

    private final EventService eventService;

    @GetMapping
    @Operation(
            summary = "List events",
            description = "Returns a paginated list of events, optionally filtered by name (q), status (UPCOMING/LIVE/DONE), and location (city, state, or country of any scheduled show)."
    )
    public ResponseEntity<PageResponse<EventDto>> getEvents(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "status", required = false) EventStatus status,
            @RequestParam(name = "location", required = false) String location,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(eventService.getEvents(query, status, location, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get event by ID", description = "Returns details of a single event.")
    public ResponseEntity<EventDto> getEventById(@PathVariable UUID id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @PostMapping
    @Operation(summary = "Create event", description = "Creates a new event. Status defaults to UPCOMING if omitted.")
    public ResponseEntity<EventDto> createEvent(@Valid @RequestBody EventDto request) {
        EventDto created = eventService.createEvent(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update event", description = "Partially updates an event's name, description, or status (UPCOMING/LIVE/DONE).")
    public ResponseEntity<EventDto> updateEvent(@PathVariable UUID id, @RequestBody EventDto request) {
        return ResponseEntity.ok(eventService.updateEvent(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete event", description = "Deletes an event by ID. Fails with 409 if the event has scheduled shows.")
    public ResponseEntity<Void> deleteEvent(@PathVariable UUID id) {
        eventService.deleteEvent(id);
        return ResponseEntity.noContent().build();
    }
}
