package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.BookingDto;
import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.dto.TicketDto;
import io.github.kanish2003.ticketbooking.entity.Booking;
import io.github.kanish2003.ticketbooking.entity.Payment;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.entity.Show;
import io.github.kanish2003.ticketbooking.entity.Ticket;
import io.github.kanish2003.ticketbooking.enums.BookingStatus;
import io.github.kanish2003.ticketbooking.enums.PaymentStatus;
import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import io.github.kanish2003.ticketbooking.enums.TicketStatus;
import io.github.kanish2003.ticketbooking.exception.ConflictException;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.BookingMapper;
import io.github.kanish2003.ticketbooking.mapper.TicketMapper;
import io.github.kanish2003.ticketbooking.repository.BookingRepository;
import io.github.kanish2003.ticketbooking.repository.PaymentRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import io.github.kanish2003.ticketbooking.repository.ShowRepository;
import io.github.kanish2003.ticketbooking.repository.TicketRepository;
import io.github.kanish2003.ticketbooking.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final int MAX_PAGE_SIZE = 100;

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final BookingMapper bookingMapper;
    private final TicketMapper ticketMapper;

    @Transactional(readOnly = true)
    public BookingDto getBookingById(UUID id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
        List<Ticket> tickets = ticketRepository.findByBookingIdOrderByCreatedAtAsc(id);
        return bookingMapper.toDto(booking, tickets);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingDto> getBookingsByUserId(UUID userId, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found: " + userId);
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Booking> bookings = bookingRepository.findByUserId(userId, pageable);
        return PageResponse.from(bookings.map(b ->
                bookingMapper.toDto(b, ticketRepository.findByBookingIdOrderByCreatedAtAsc(b.getId()))));
    }

    @Transactional(readOnly = true)
    public List<TicketDto> getTicketsByBookingId(UUID bookingId) {
        if (!bookingRepository.existsById(bookingId)) {
            throw new ResourceNotFoundException("Booking not found: " + bookingId);
        }
        return ticketMapper.toDtoList(ticketRepository.findByBookingIdOrderByCreatedAtAsc(bookingId));
    }

    @Transactional
    public BookingDto cancelBooking(UUID id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Booking is already cancelled");
        }

        Show show = showRepository.findById(booking.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + booking.getShowId()));
        if (!show.getStartsAt().isAfter(Instant.now())) {
            throw new ConflictException("Cannot cancel a booking after the show has started");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        List<Ticket> tickets = ticketRepository.findByBookingIdOrderByCreatedAtAsc(id);
        for (Ticket ticket : tickets) {
            ticket.setStatus(TicketStatus.CANCELLED);
        }
        ticketRepository.saveAll(tickets);

        List<Seat> seats = seatRepository.findAllForUpdateByHoldId(booking.getHoldId());
        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setHoldId(null);
        }
        seatRepository.saveAll(seats);

        Payment payment = paymentRepository.findById(booking.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + booking.getPaymentId()));
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(Instant.now());
        paymentRepository.save(payment);

        return bookingMapper.toDto(booking, tickets);
    }
}
