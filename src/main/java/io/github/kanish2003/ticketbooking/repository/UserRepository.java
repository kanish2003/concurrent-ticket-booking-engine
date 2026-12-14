package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.User;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {
}
