package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.dto.SeatDto;
import io.github.kanish2003.ticketbooking.dto.ShowDto;
import io.github.kanish2003.ticketbooking.entity.Seat;
import io.github.kanish2003.ticketbooking.entity.Show;
import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.ShowMapper;
import io.github.kanish2003.ticketbooking.repository.EventRepository;
import io.github.kanish2003.ticketbooking.repository.SeatRepository;
import io.github.kanish2003.ticketbooking.repository.ShowRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
public class ShowService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ShowRepository showRepository;
    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final ShowMapper showMapper;

    @Transactional
    public ShowDto createShow(ShowDto request) {
        if (!eventRepository.existsById(request.getEventId())) {
            throw new ResourceNotFoundException("Event not found: " + request.getEventId());
        }
        Show show = showRepository.saveAndFlush(showMapper.toEntity(request));
        if (request.getSeats() != null && !request.getSeats().isEmpty()) {
            List<Seat> seats = new ArrayList<>();
            for (SeatDto s : request.getSeats()) {
                seats.add(new Seat(
                        UUID.randomUUID(),
                        show.getId(),
                        s.getExternalId(),
                        s.getSection(),
                        s.getPrice(),
                        SeatStatus.AVAILABLE,
                        null
                ));
            }
            seatRepository.saveAllAndFlush(seats);
        }
        return showMapper.toDto(show);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShowDto> getShowsByEventId(
            UUID eventId,
            String city,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size
    ) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event not found: " + eventId);
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "startsAt"));

        String cityPattern = (city == null || city.isBlank())
                ? null
                : "%" + city.trim().toLowerCase() + "%";
        Instant fromInstant = fromDate != null ? fromDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant toInstant = toDate != null ? toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        Page<Show> shows = showRepository.findByEventIdWithFilters(
                eventId, cityPattern, fromInstant, toInstant, pageable
        );
        return PageResponse.from(shows.map(showMapper::toDto));
    }

    @Transactional(readOnly = true)
    public ShowDto getShowById(UUID id) {
        Show show = showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + id));
        return showMapper.toDto(show);
    }

    @Transactional
    public void deleteShow(UUID id) {
        if (!showRepository.existsById(id)) {
            throw new ResourceNotFoundException("Show not found: " + id);
        }
        showRepository.deleteById(id);
        showRepository.flush();
    }
}
