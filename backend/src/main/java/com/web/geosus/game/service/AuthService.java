package com.web.geosus.game.service;

import com.web.geosus.game.dto.ResponseDtos.AuthResponse;
import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    public static final int MAX_NAME_LENGTH = 30;
    public static final int MIN_PASSWORD_LENGTH = 4;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final PlayerRepository playerRepository;

    public synchronized AuthResponse register(String name, String password) {
        String trimmedName = name == null ? "" : name.strip();

        if (trimmedName.isEmpty() || trimmedName.length() > MAX_NAME_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid name.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password too short.");
        }
        if (playerRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Name taken.");
        }

        Player player = playerRepository.save(Player.builder()
                .name(trimmedName)
                .passwordHash(passwordEncoder.encode(password))
                .build());
        return toResponse(player);
    }

    public synchronized AuthResponse login(String name, String password) {
        Player player = playerRepository.findByNameIgnoreCase(name == null ? "" : name.strip())
                .filter(p -> password != null && passwordEncoder.matches(password, p.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials."));

        player.setToken(UUID.randomUUID());
        player = playerRepository.save(player);
        return toResponse(player);
    }

    private static AuthResponse toResponse(Player player) {
        return new AuthResponse(player.getId(), player.getName(), player.getToken());
    }
}
