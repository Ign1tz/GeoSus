package com.web.geosus.game.repository;

import com.web.geosus.game.model.entities.Guess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GuessRepository extends JpaRepository<Guess, Long> {

    List<Guess> findByGameMatchIdOrderByIdAsc(UUID matchId);
}
