package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.BookingDto;
import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.dto.TicketDto;
import io.github.kanish2003.ticketbooking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Bookings & Tickets", description = "Booking lookup, ticket retrieval, and cancellation endpoints")
public class BookingController {

    private final BookingService bookingService;

    @GetMapping("/bookings/{id}")
    @Operation(summary = "Get booking by ID", description = "Returns booking details along with its tickets.")
    public ResponseEntity<BookingDto> getBookingById(@PathVariable UUID id) {
        return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @GetMapping("/users/{userId}/bookings")
    @Operation(summary = "List bookings for a user", description = "Returns a paginated list of a user's bookings sorted by createdAt DESC.")
    public ResponseEntity<PageResponse<BookingDto>> getBookingsByUserId(
            @PathVariable UUID userId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(bookingService.getBookingsByUserId(userId, page, size));
    }

    @GetMapping("/bookings/{id}/tickets")
    @Operation(summary = "List tickets for a booking", description = "Returns all tickets belonging to the given booking.")
    public ResponseEntity<List<TicketDto>> getTicketsByBookingId(@PathVariable UUID id) {
        return ResponseEntity.ok(bookingService.getTicketsByBookingId(id));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Operation(
            summary = "Cancel a confirmed booking",
            description = "Cancels a CONFIRMED booking before show start, releases seats back to AVAILABLE, cancels tickets, and marks payment REFUNDED."
    )
    public ResponseEntity<BookingDto> cancelBooking(@PathVariable UUID id) {
        return ResponseEntity.ok(bookingService.cancelBooking(id));
    }
}
