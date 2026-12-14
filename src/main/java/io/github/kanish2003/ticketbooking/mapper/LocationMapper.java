package io.github.kanish2003.ticketbooking.mapper;

import io.github.kanish2003.ticketbooking.dto.CityDto;
import io.github.kanish2003.ticketbooking.dto.CountryDto;
import io.github.kanish2003.ticketbooking.dto.VenueDto;
import io.github.kanish2003.ticketbooking.entity.City;
import io.github.kanish2003.ticketbooking.entity.Country;
import io.github.kanish2003.ticketbooking.entity.Venue;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LocationMapper {

    CountryDto toCountryDto(Country country);

    List<CountryDto> toCountryDtoList(List<Country> countries);

    @Mapping(target = "id", expression = "java(java.util.UUID.randomUUID())")
    @Mapping(target = "isoCode", expression = "java(dto.getIsoCode().trim().toUpperCase())")
    @Mapping(target = "name", expression = "java(dto.getName().trim())")
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    Country toCountryEntity(CountryDto dto);

    CityDto toCityDto(City city);

    List<CityDto> toCityDtoList(List<City> cities);

    @Mapping(target = "id", expression = "java(java.util.UUID.randomUUID())")
    @Mapping(target = "name", expression = "java(dto.getName().trim())")
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    City toCityEntity(CityDto dto);

    VenueDto toVenueDto(Venue venue);

    List<VenueDto> toVenueDtoList(List<Venue> venues);

    @Mapping(target = "id", expression = "java(java.util.UUID.randomUUID())")
    @Mapping(target = "name", expression = "java(dto.getName().trim())")
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    Venue toVenueEntity(VenueDto dto);
}
