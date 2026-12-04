package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MatchPlayerRepository extends JpaRepository<MatchPlayer, Long> {

    List<MatchPlayer> findByGameMatchIdOrderByTurnOrderAsc(UUID matchId);

    Optional<MatchPlayer> findByGameMatchIdAndPlayerId(UUID matchId, UUID playerId);

    Optional<MatchPlayer> findFirstByPlayerIdAndGameMatchStatusIn(UUID playerId, Collection<MatchStatus> statuses);
}
