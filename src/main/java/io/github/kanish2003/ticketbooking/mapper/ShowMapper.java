package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.ShowDto;
import io.github.kanish2003.ticketbooking.entity.Show;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShowMapper {

    ShowDto toDto(Show show);

    @Mapping(target = "id", expression = "java(java.util.UUID.randomUUID())")
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    Show toEntity(ShowDto dto);
}
