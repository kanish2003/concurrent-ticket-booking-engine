package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.HoldDto;
import io.github.kanish2003.ticketbooking.service.HoldService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/holds")
@RequiredArgsConstructor
@Tag(name = "Holds", description = "Temporary seat reservation (hold) endpoints")
public class HoldController {

    private final HoldService holdService;

    @PostMapping
    @Operation(
            summary = "Create a seat hold",
            description = "Atomically locks 1 to 6 available seats for 5 minutes. Enforces one active hold per user per show and prevents deadlocks via deterministic row locking."
    )
    public ResponseEntity<HoldDto> createHold(@Valid @RequestBody HoldDto request) {
        HoldDto created = holdService.createHold(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get hold by ID", description = "Returns hold details and its currently held seats.")
    public ResponseEntity<HoldDto> getHoldById(@PathVariable UUID id) {
        return ResponseEntity.ok(holdService.getHoldById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Release an active hold", description = "Releases an ACTIVE hold early and returns its seats to AVAILABLE.")
    public ResponseEntity<Void> releaseHold(@PathVariable UUID id) {
        holdService.releaseHold(id);
        return ResponseEntity.noContent().build();
    }
}
