package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.QueueEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {

    Optional<QueueEntry> findByPlayerId(UUID playerId);

    boolean existsByPlayerId(UUID playerId);

    List<QueueEntry> findAllByOrderByJoinedAtAscIdAsc();
}
