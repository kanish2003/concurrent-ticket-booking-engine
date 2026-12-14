package io.github.kanish2003.ticketbooking.controller;

import io.github.kanish2003.ticketbooking.dto.CityDto;
import io.github.kanish2003.ticketbooking.dto.CountryDto;
import io.github.kanish2003.ticketbooking.dto.VenueDto;
import io.github.kanish2003.ticketbooking.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Locations & Venues", description = "Reference data (countries, cities) and venue management endpoints")
public class LocationController {

    private final LocationService locationService;

    @GetMapping("/countries")
    @Operation(summary = "List countries")
    public ResponseEntity<List<CountryDto>> getCountries() {
        return ResponseEntity.ok(locationService.getCountries());
    }

    @PostMapping("/countries")
    @Operation(summary = "Create country (admin)")
    public ResponseEntity<CountryDto> createCountry(@Valid @RequestBody CountryDto request) {
        CountryDto created = locationService.createCountry(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/cities")
    @Operation(summary = "List cities", description = "Optionally filtered by countryId.")
    public ResponseEntity<List<CityDto>> getCities(@RequestParam(name = "countryId", required = false) UUID countryId) {
        return ResponseEntity.ok(locationService.getCities(countryId));
    }

    @PostMapping("/cities")
    @Operation(summary = "Create city (admin)")
    public ResponseEntity<CityDto> createCity(@Valid @RequestBody CityDto request) {
        CityDto created = locationService.createCity(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/venues")
    @Operation(summary = "List venues", description = "Optionally filtered by cityId.")
    public ResponseEntity<List<VenueDto>> getVenues(@RequestParam(name = "cityId", required = false) UUID cityId) {
        return ResponseEntity.ok(locationService.getVenues(cityId));
    }

    @GetMapping("/venues/{id}")
    @Operation(summary = "Get venue by ID")
    public ResponseEntity<VenueDto> getVenueById(@PathVariable UUID id) {
        return ResponseEntity.ok(locationService.getVenueById(id));
    }

    @PostMapping("/venues")
    @Operation(summary = "Create venue (admin)")
    public ResponseEntity<VenueDto> createVenue(@Valid @RequestBody VenueDto request) {
        VenueDto created = locationService.createVenue(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}
