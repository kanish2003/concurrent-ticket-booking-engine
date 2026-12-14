package io.github.kanish2003.ticketbooking.service;

import io.github.kanish2003.ticketbooking.dto.CityDto;
import io.github.kanish2003.ticketbooking.dto.CountryDto;
import io.github.kanish2003.ticketbooking.dto.VenueDto;
import io.github.kanish2003.ticketbooking.entity.Venue;
import io.github.kanish2003.ticketbooking.exception.ResourceNotFoundException;
import io.github.kanish2003.ticketbooking.mapper.LocationMapper;
import io.github.kanish2003.ticketbooking.repository.CityRepository;
import io.github.kanish2003.ticketbooking.repository.CountryRepository;
import io.github.kanish2003.ticketbooking.repository.VenueRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final CountryRepository countryRepository;
    private final CityRepository cityRepository;
    private final VenueRepository venueRepository;
    private final LocationMapper locationMapper;

    @Transactional(readOnly = true)
    public List<CountryDto> getCountries() {
        return locationMapper.toCountryDtoList(countryRepository.findAllByOrderByNameAsc());
    }

    @Transactional
    public CountryDto createCountry(CountryDto request) {
        return locationMapper.toCountryDto(
                countryRepository.saveAndFlush(locationMapper.toCountryEntity(request)));
    }

    @Transactional(readOnly = true)
    public List<CityDto> getCities(UUID countryId) {
        return locationMapper.toCityDtoList(
                countryId != null
                        ? cityRepository.findByCountryIdOrderByNameAsc(countryId)
                        : cityRepository.findAllByOrderByNameAsc()
        );
    }

    @Transactional
    public CityDto createCity(CityDto request) {
        if (!countryRepository.existsById(request.getCountryId())) {
            throw new ResourceNotFoundException("Country not found: " + request.getCountryId());
        }
        return locationMapper.toCityDto(
                cityRepository.saveAndFlush(locationMapper.toCityEntity(request)));
    }

    @Transactional(readOnly = true)
    public List<VenueDto> getVenues(UUID cityId) {
        return locationMapper.toVenueDtoList(
                cityId != null
                        ? venueRepository.findByCityIdOrderByNameAsc(cityId)
                        : venueRepository.findAllByOrderByNameAsc()
        );
    }

    @Transactional(readOnly = true)
    public VenueDto getVenueById(UUID id) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found: " + id));
        return locationMapper.toVenueDto(venue);
    }

    @Transactional
    public VenueDto createVenue(VenueDto request) {
        if (!cityRepository.existsById(request.getCityId())) {
            throw new ResourceNotFoundException("City not found: " + request.getCityId());
        }
        return locationMapper.toVenueDto(
                venueRepository.saveAndFlush(locationMapper.toVenueEntity(request)));
    }
}
