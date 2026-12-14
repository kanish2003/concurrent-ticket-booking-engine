package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.PaymentCallbackDto;
import io.github.kanish2003.ticketbooking.dto.PaymentDto;
import io.github.kanish2003.ticketbooking.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment initiation and gateway callback endpoints")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(
            summary = "Initiate payment for an active hold",
            description = "Transitions the hold to PAYMENT_IN_PROGRESS and creates an IN_PROGRESS payment record before the gateway call."
    )
    public ResponseEntity<PaymentDto> initiatePayment(@Valid @RequestBody PaymentDto request) {
        PaymentDto created = paymentService.initiatePayment(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/callback")
    @Operation(
            summary = "Handle payment gateway callback",
            description = "Idempotently processes SUCCEEDED (confirms booking + creates tickets) or FAILED (releases/restores hold) payment outcomes."
    )
    public ResponseEntity<PaymentDto> handleCallback(
            @PathVariable UUID id,
            @Valid @RequestBody PaymentCallbackDto callback
    ) {
        return ResponseEntity.ok(paymentService.handleCallback(id, callback));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment by ID", description = "Returns current payment status and associated bookingId if confirmed.")
    public ResponseEntity<PaymentDto> getPaymentById(@PathVariable UUID id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }
}
