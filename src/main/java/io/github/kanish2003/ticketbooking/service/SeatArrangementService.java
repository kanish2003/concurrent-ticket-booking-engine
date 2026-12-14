package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.SeatArrangementDto;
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
import io.github.kanish2003.ticketbooking.repository.VenueRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SeatArrangementService {

    private final ShowRepository showRepository;
    private final VenueRepository venueRepository;
    private final SeatArrangementRepository seatArrangementRepository;
    private final SeatRepository seatRepository;
    private final SeatMapper seatMapper;

    @Transactional
    public SeatArrangementDto createSeatArrangement(UUID venueId, SeatArrangementDto request) {
        if (!venueRepository.existsById(venueId)) {
            throw new ResourceNotFoundException("Venue not found: " + venueId);
        }
        SeatArrangement saved = seatArrangementRepository.saveAndFlush(new SeatArrangement(
                UUID.randomUUID(),
                venueId,
                request.getBlueprint(),
                Instant.now()
        ));
        return new SeatArrangementDto(
                saved.getId(),
                saved.getVenueId(),
                saved.getBlueprint(),
                saved.getCreatedAt()
        );
    }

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
