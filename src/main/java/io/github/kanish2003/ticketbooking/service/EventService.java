package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.EventDto;
import io.github.kanish2003.ticketbooking.dto.PageResponse;
import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.EventMapper;
import io.github.kanish2003.ticketbooking.repository.EventRepository;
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
public class EventService {

    private static final int MAX_PAGE_SIZE = 100;

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    @Transactional(readOnly = true)
    public PageResponse<EventDto> getEvents(
            String query,
            EventStatus status,
            String location,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        String queryPattern = toLikePattern(query);
        String locationPattern = toLikePattern(location);

        Page<Event> events = eventRepository.searchEvents(queryPattern, status, locationPattern, pageable);
        return PageResponse.from(events.map(eventMapper::toDto));
    }

    @Transactional(readOnly = true)
    public EventDto getEventById(UUID id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
        return eventMapper.toDto(event);
    }

    @Transactional
    public EventDto createEvent(EventDto request) {
        Event event = eventMapper.toEntity(request);
        return eventMapper.toDto(eventRepository.save(event));
    }

    @Transactional
    public EventDto updateEvent(UUID id, EventDto request) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
        if (request.getName() != null && !request.getName().isBlank()) {
            event.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            event.setStatus(request.getStatus());
        }
        return eventMapper.toDto(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(UUID id) {
        if (!eventRepository.existsById(id)) {
            throw new ResourceNotFoundException("Event not found: " + id);
        }
        eventRepository.deleteById(id);
        eventRepository.flush();
    }

    private String toLikePattern(String value) {
        return (value == null || value.isBlank()) ? null : "%" + value.trim().toLowerCase() + "%";
    }
}
