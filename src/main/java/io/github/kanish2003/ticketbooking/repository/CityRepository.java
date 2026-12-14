package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.City;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CityRepository extends JpaRepository<City, UUID> {

    List<City> findAllByOrderByNameAsc();

    List<City> findByCountryIdOrderByNameAsc(UUID countryId);
}
