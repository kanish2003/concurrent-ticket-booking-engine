package io.github.kanish2003.ticketbooking.dto;

import io.github.kanish2003.ticketbooking.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCallbackDto {

    @NotNull(message = "status must not be null (SUCCEEDED or FAILED)")
    private PaymentStatus status;

    private String gatewayReference;
}
