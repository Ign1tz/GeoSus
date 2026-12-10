package com.web.geosus.game.service;

import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;

    public Player getPlayerByToken(UUID token) {
        if (token == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing token.");
        }
        return playerRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token."));
    }

    public Player getPlayerById(UUID id) {
        return playerRepository.findById(id).orElseThrow();
    }
}
