package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.GameMatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MatchRepository extends JpaRepository<GameMatch, UUID> {
}
