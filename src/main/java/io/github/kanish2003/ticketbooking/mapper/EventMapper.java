package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.EventDto;
import io.github.kanish2003.ticketbooking.entity.Event;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface EventMapper {

    EventDto toDto(Event event);

    @Mapping(target = "id", expression = "java(java.util.UUID.randomUUID())")
    @Mapping(target = "name", source = "name", qualifiedByName = "trimName")
    @Mapping(target = "status", source = "status", defaultValue = "UPCOMING")
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    Event toEntity(EventDto dto);

    @Named("trimName")
    default String trimName(String name) {
        return name == null ? null : name.trim();
    }
}
