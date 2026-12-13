package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.SeatDto;
import io.github.kanish2003.ticketbooking.entity.Seat;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SeatMapper {

    SeatDto toDto(Seat seat);

    List<SeatDto> toDtoList(List<Seat> seats);
}
