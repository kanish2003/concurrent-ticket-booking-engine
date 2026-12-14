package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.entity.Hold;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import io.github.kanish2003.ticketbooking.repository.HoldRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class HoldExpirySweeper {

    private final HoldRepository holdRepository;
    private final SeatRepository seatRepository;

    @Scheduled(fixedDelayString = "${app.hold-sweeper.delay-ms:30000}")
    @Transactional
    public int expireStaleHolds() {
        List<Hold> expiredHolds = holdRepository.findByStatusAndExpiresAtBefore(HoldStatus.ACTIVE, Instant.now());
        for (Hold hold : expiredHolds) {
            List<Seat> seats = seatRepository.findAllForUpdateByHoldId(hold.getId());
            for (Seat seat : seats) {
                seat.setStatus(SeatStatus.AVAILABLE);
                seat.setHoldId(null);
            }
            seatRepository.saveAll(seats);
            hold.setStatus(HoldStatus.EXPIRED);
        }
        holdRepository.saveAll(expiredHolds);
        return expiredHolds.size();
    }
}
