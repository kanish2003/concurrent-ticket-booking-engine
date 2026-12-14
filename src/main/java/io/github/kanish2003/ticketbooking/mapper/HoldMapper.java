package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.HoldDto;
import io.github.kanish2003.ticketbooking.entity.Hold;
import io.github.kanish2003.ticketbooking.entity.Seat;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = SeatMapper.class)
public interface HoldMapper {

    @Mapping(target = "seats", source = "seats")
    @Mapping(target = "seatIds", expression = "java(extractSeatIds(seats))")
    HoldDto toDto(Hold hold, List<Seat> seats);

    default List<UUID> extractSeatIds(List<Seat> seats) {
        return seats == null ? List.of() : seats.stream().map(Seat::getId).toList();
    }
}
