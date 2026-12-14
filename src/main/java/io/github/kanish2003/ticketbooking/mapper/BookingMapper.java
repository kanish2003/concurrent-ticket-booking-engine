package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.BookingDto;
import io.github.kanish2003.ticketbooking.entity.Booking;
import io.github.kanish2003.ticketbooking.entity.Ticket;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = TicketMapper.class)
public interface BookingMapper {

    @Mapping(target = "tickets", source = "tickets")
    BookingDto toDto(Booking booking, List<Ticket> tickets);
}
