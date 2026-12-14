package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.PaymentCallbackDto;
import io.github.kanish2003.ticketbooking.dto.PaymentDto;
import io.github.kanish2003.ticketbooking.entity.Booking;
import io.github.kanish2003.ticketbooking.entity.Hold;
import io.github.kanish2003.ticketbooking.entity.Payment;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.entity.Show;
import io.github.kanish2003.ticketbooking.entity.Ticket;
import io.github.kanish2003.ticketbooking.enums.BookingStatus;
import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import io.github.kanish2003.ticketbooking.enums.PaymentStatus;
import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import io.github.kanish2003.ticketbooking.enums.TicketStatus;
import io.github.kanish2003.ticketbooking.exception.ConflictException;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.PaymentMapper;
import io.github.kanish2003.ticketbooking.repository.BookingRepository;
import io.github.kanish2003.ticketbooking.repository.HoldRepository;
import io.github.kanish2003.ticketbooking.repository.PaymentRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import io.github.kanish2003.ticketbooking.repository.ShowRepository;
import io.github.kanish2003.ticketbooking.repository.TicketRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Set<PaymentStatus> ACTIVE_OR_DONE =
            EnumSet.of(PaymentStatus.IN_PROGRESS, PaymentStatus.SUCCEEDED);
    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PaymentRepository paymentRepository;
    private final HoldRepository holdRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final PaymentMapper paymentMapper;

    @Transactional
    public PaymentDto initiatePayment(PaymentDto request) {
        Hold hold = holdRepository.findById(request.getHoldId())
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found: " + request.getHoldId()));

        Instant now = Instant.now();
        if (hold.getStatus() != HoldStatus.ACTIVE) {
            throw new ConflictException("Hold is not ACTIVE (current status: " + hold.getStatus() + ")");
        }
        if (hold.getExpiresAt().isBefore(now)) {
            expireHold(hold);
            throw new ConflictException("Hold has expired");
        }
        if (paymentRepository.existsByHoldIdAndStatusIn(hold.getId(), ACTIVE_OR_DONE)) {
            throw new ConflictException("An active or succeeded payment already exists for this hold");
        }

        hold.setStatus(HoldStatus.PAYMENT_IN_PROGRESS);
        holdRepository.save(hold);

        Payment payment = new Payment(
                UUID.randomUUID(),
                hold.getId(),
                hold.getTotalAmount(),
                request.getPaymentMethod(),
                PaymentStatus.IN_PROGRESS,
                "GW-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                now,
                now
        );
        paymentRepository.saveAndFlush(payment);

        return paymentMapper.toDto(payment, null);
    }

    @Transactional
    public PaymentDto handleCallback(UUID paymentId, PaymentCallbackDto callback) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (callback.getStatus() != PaymentStatus.SUCCEEDED && callback.getStatus() != PaymentStatus.FAILED) {
            throw new ConflictException("Callback status must be SUCCEEDED or FAILED");
        }

        // Idempotent handling: if already finalized, return existing state
        if (payment.getStatus() != PaymentStatus.IN_PROGRESS) {
            UUID existingBookingId = bookingRepository.findByPaymentId(payment.getId())
                    .map(Booking::getId)
                    .orElse(null);
            return paymentMapper.toDto(payment, existingBookingId);
        }

        Instant now = Instant.now();
        if (callback.getGatewayReference() != null && !callback.getGatewayReference().isBlank()) {
            payment.setGatewayReference(callback.getGatewayReference().trim());
        }
        payment.setUpdatedAt(now);

        Hold hold = holdRepository.findById(payment.getHoldId())
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found: " + payment.getHoldId()));

        if (callback.getStatus() == PaymentStatus.FAILED) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            if (hold.getExpiresAt().isBefore(now)) {
                expireHold(hold);
            } else {
                hold.setStatus(HoldStatus.ACTIVE);
                holdRepository.save(hold);
            }
            return paymentMapper.toDto(payment, null);
        }

        // Payment SUCCEEDED: check if hold expired before confirmation -> auto-refund
        if (hold.getStatus() != HoldStatus.PAYMENT_IN_PROGRESS || hold.getExpiresAt().isBefore(now)) {
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
            if (hold.getStatus() != HoldStatus.EXPIRED && hold.getStatus() != HoldStatus.CONFIRMED) {
                expireHold(hold);
            }
            return paymentMapper.toDto(payment, null);
        }

        payment.setStatus(PaymentStatus.SUCCEEDED);
        paymentRepository.save(payment);

        List<Seat> seats = seatRepository.findAllForUpdateByHoldId(hold.getId());
        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.BOOKED);
        }
        seatRepository.saveAll(seats);

        hold.setStatus(HoldStatus.CONFIRMED);
        holdRepository.save(hold);

        Show show = showRepository.findById(hold.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + hold.getShowId()));

        Booking booking = new Booking(
                UUID.randomUUID(),
                generateReference(),
                hold.getUserId(),
                hold.getId(),
                hold.getShowId(),
                payment.getId(),
                payment.getAmount(),
                BookingStatus.CONFIRMED,
                null,
                now,
                new ArrayList<>()
        );
        bookingRepository.saveAndFlush(booking);

        List<Ticket> tickets = new ArrayList<>();
        for (Seat seat : seats) {
            tickets.add(new Ticket(
                    UUID.randomUUID(),
                    booking.getId(),
                    show.getEventId(),
                    show.getId(),
                    seat.getId(),
                    seat.getPrice(),
                    TicketStatus.ACTIVE,
                    now
            ));
        }
        ticketRepository.saveAllAndFlush(tickets);

        return paymentMapper.toDto(payment, booking.getId());
    }

    @Transactional(readOnly = true)
    public PaymentDto getPaymentById(UUID id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + id));
        UUID bookingId = bookingRepository.findByPaymentId(payment.getId())
                .map(Booking::getId)
                .orElse(null);
        return paymentMapper.toDto(payment, bookingId);
    }

    private void expireHold(Hold hold) {
        List<Seat> seats = seatRepository.findAllForUpdateByHoldId(hold.getId());
        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setHoldId(null);
        }
        seatRepository.saveAll(seats);
        hold.setStatus(HoldStatus.EXPIRED);
        holdRepository.save(hold);
    }

    private String generateReference() {
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(REF_CHARS.charAt(RANDOM.nextInt(REF_CHARS.length())));
        }
        return sb.toString();
    }
}
