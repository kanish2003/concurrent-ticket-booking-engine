package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.PaymentDto;
import io.github.kanish2003.ticketbooking.entity.Payment;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "bookingId", source = "bookingId")
    PaymentDto toDto(Payment payment, UUID bookingId);
}
