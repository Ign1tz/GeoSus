package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlayerRepository extends JpaRepository<Player, UUID> {

    Optional<Player> findByToken(UUID token);

    Optional<Player> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
