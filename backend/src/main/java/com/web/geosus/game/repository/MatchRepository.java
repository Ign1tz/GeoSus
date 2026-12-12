package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.GameMatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<GameMatch, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from GameMatch m where m.id = :matchId")
    Optional<GameMatch> findByIdForUpdate(@Param("matchId") UUID matchId);
}
