package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.HoldDto;
import io.github.kanish2003.ticketbooking.entity.Hold;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import io.github.kanish2003.ticketbooking.exception.ConflictException;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.HoldMapper;
import io.github.kanish2003.ticketbooking.repository.HoldRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import io.github.kanish2003.ticketbooking.repository.ShowRepository;
import io.github.kanish2003.ticketbooking.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HoldService {

    private static final Duration HOLD_TTL = Duration.ofMinutes(5);
    private static final Set<HoldStatus> ACTIVE_HOLD_STATUSES =
            EnumSet.of(HoldStatus.ACTIVE, HoldStatus.PAYMENT_IN_PROGRESS);

    private final HoldRepository holdRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final UserRepository userRepository;
    private final HoldMapper holdMapper;

    @Transactional
    public HoldDto createHold(HoldDto request) {
        UUID userId = request.getUserId();
        UUID showId = request.getShowId();
        List<UUID> uniqueSortedSeatIds = new ArrayList<>(new TreeSet<>(request.getSeatIds()));

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found: " + userId);
        }
        if (!showRepository.existsById(showId)) {
            throw new ResourceNotFoundException("Show not found: " + showId);
        }
        if (holdRepository.existsByUserIdAndShowIdAndStatusIn(userId, showId, ACTIVE_HOLD_STATUSES)) {
            throw new ConflictException("User already has an active hold for this show");
        }

        List<Seat> lockedSeats = seatRepository.findAllForUpdateByShowIdAndIdIn(showId, uniqueSortedSeatIds);
        if (lockedSeats.size() != uniqueSortedSeatIds.size()) {
            throw new ResourceNotFoundException("One or more requested seats do not exist for this show");
        }

        for (Seat seat : lockedSeats) {
            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                throw new ConflictException("Seat is not available: " + seat.getExternalId());
            }
        }

        BigDecimal totalAmount = lockedSeats.stream()
                .map(Seat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Instant now = Instant.now();
        Hold hold = new Hold(
                UUID.randomUUID(),
                userId,
                showId,
                HoldStatus.ACTIVE,
                totalAmount,
                now.plus(HOLD_TTL),
                now,
                new ArrayList<>()
        );
        holdRepository.saveAndFlush(hold);

        for (Seat seat : lockedSeats) {
            seat.setStatus(SeatStatus.HELD);
            seat.setHoldId(hold.getId());
        }
        seatRepository.saveAll(lockedSeats);

        return holdMapper.toDto(hold, lockedSeats);
    }

    @Transactional(readOnly = true)
    public HoldDto getHoldById(UUID id) {
        Hold hold = holdRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found: " + id));
        List<Seat> seats = seatRepository.findByHoldIdOrderBySectionAscExternalIdAsc(id);
        return holdMapper.toDto(hold, seats);
    }

    @Transactional
    public void releaseHold(UUID id) {
        Hold hold = holdRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found: " + id));

        if (hold.getStatus() != HoldStatus.ACTIVE) {
            throw new ConflictException("Only ACTIVE holds can be released (current status: " + hold.getStatus() + ")");
        }

        List<Seat> heldSeats = seatRepository.findAllForUpdateByHoldId(id);
        for (Seat seat : heldSeats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setHoldId(null);
        }
        seatRepository.saveAll(heldSeats);

        hold.setStatus(HoldStatus.EXPIRED);
        holdRepository.save(hold);
    }
}
