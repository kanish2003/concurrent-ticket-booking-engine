package io.github.kanish2003.ticketbooking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kanish2003.ticketbooking.dto.EventDto;
import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class EventMapperTest {

    private final EventMapper eventMapper = Mappers.getMapper(EventMapper.class);

    @Test
    void toDto_mapsAllFields() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-01T10:00:00Z");
        Event event = new Event(id, "Coldplay World Tour", "Live concert", EventStatus.LIVE, createdAt);

        EventDto dto = eventMapper.toDto(event);

        assertThat(dto.getId()).isEqualTo(id);
        assertThat(dto.getName()).isEqualTo("Coldplay World Tour");
        assertThat(dto.getDescription()).isEqualTo("Live concert");
        assertThat(dto.getStatus()).isEqualTo(EventStatus.LIVE);
        assertThat(dto.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void toEntity_trimsNameDefaultsStatusAndGeneratesIdAndTimestamp() {
        EventDto dto = new EventDto(null, "  Arijit Singh Live  ", "Arena concert", null, null);

        Event event = eventMapper.toEntity(dto);

        assertThat(event.getId()).isNotNull();
        assertThat(event.getName()).isEqualTo("Arijit Singh Live");
        assertThat(event.getDescription()).isEqualTo("Arena concert");
        assertThat(event.getStatus()).isEqualTo(EventStatus.UPCOMING);
        assertThat(event.getCreatedAt()).isNotNull();
    }
}
