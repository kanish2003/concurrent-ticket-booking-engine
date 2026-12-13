package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.SeatDto;
import io.github.kanish2003.ticketbooking.dto.ShowSeatArrangementDto;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.entity.SeatArrangement;
import io.github.kanish2003.ticketbooking.entity.Show;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.SeatMapper;
import io.github.kanish2003.ticketbooking.repository.SeatArrangementRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import io.github.kanish2003.ticketbooking.repository.ShowRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SeatArrangementService {

    private final ShowRepository showRepository;
    private final SeatArrangementRepository seatArrangementRepository;
    private final SeatRepository seatRepository;
    private final SeatMapper seatMapper;

    @Transactional(readOnly = true)
    public ShowSeatArrangementDto getSeatArrangementForShow(UUID showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + showId));

        SeatArrangement arrangement = seatArrangementRepository.findById(show.getSeatArrangementId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Seat arrangement not found: " + show.getSeatArrangementId()));

        List<Seat> seats = seatRepository.findByShowIdOrderBySectionAscExternalIdAsc(showId);
        List<SeatDto> seatDtos = seatMapper.toDtoList(seats);

        return new ShowSeatArrangementDto(
                show.getId(),
                show.getVenueId(),
                arrangement.getId(),
                arrangement.getBlueprint(),
                seatDtos
        );
    }
}
