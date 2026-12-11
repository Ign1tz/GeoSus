package com.web.geosus.game.service;

import com.web.geosus.game.dto.ResponseDtos.LobbyPlayerDto;
import com.web.geosus.game.dto.ResponseDtos.LobbyStatusDto;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.entities.Player;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LobbyService {

    private static final int MIN_PLAYERS = 3;
    private static final int MAX_PLAYERS = 5;
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final PlayerService playerService;
    private final MatchService matchService;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Lobby> lobbies = new HashMap<>();
    private final Map<UUID, Lobby> memberships = new HashMap<>();

    private record Lobby(String code, UUID voiceRoomId, List<Player> players) {
        UUID hostId() {
            return players.getFirst().getId();
        }
    }

    public synchronized LobbyStatusDto create(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        Lobby existing = memberships.get(player.getId());
        if (existing != null && existing.hostId().equals(player.getId())) {
            return view(existing);
        }
        checkAvailable(player);

        String code;
        do {
            StringBuilder generated = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                generated.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            }
            code = generated.toString();
        } while (lobbies.containsKey(code));

        Lobby lobby = new Lobby(code, UUID.randomUUID(), new ArrayList<>());
        lobbies.put(code, lobby);
        addPlayer(lobby, player);
        return view(lobby);
    }

    public synchronized LobbyStatusDto join(UUID token, String code) {
        Player player = playerService.getPlayerByToken(token);
        Lobby lobby = lobbies.get(code.strip().toUpperCase(Locale.ROOT));
        if (lobby == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lobby code not found.");
        }
        if (memberships.get(player.getId()) == lobby) {
            return view(lobby);
        }
        checkAvailable(player);
        if (lobby.players().size() >= MAX_PLAYERS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Lobby is full.");
        }
        addPlayer(lobby, player);
        return view(lobby);
    }

    public synchronized LobbyStatusDto status(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        Lobby lobby = memberships.get(player.getId());
        if (lobby != null) {
            return view(lobby);
        }
        MatchPlayer running = matchService.findRunningMatch(player);
        return running == null ? outsideLobby(null, null)
                : outsideLobby(running.getGameMatch().getId(), running.getGameMatch().getVoiceRoomId());
    }

    public synchronized LobbyStatusDto leave(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        Lobby lobby = memberships.remove(player.getId());
        if (lobby != null) {
            lobby.players().removeIf(member -> member.getId().equals(player.getId()));
            if (lobby.players().isEmpty()) {
                lobbies.remove(lobby.code());
            }
        }
        return status(token);
    }

    public synchronized LobbyStatusDto start(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        Lobby lobby = memberships.get(player.getId());
        if (lobby == null) {
            return status(token);
        }
        if (!lobby.hostId().equals(player.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the host can start the match.");
        }
        if (lobby.players().size() < MIN_PLAYERS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least " + MIN_PLAYERS + " players are required to start.");
        }

        UUID matchId = matchService.createMatch(lobby.players().stream()
                .map(member -> playerService.getPlayerById(member.getId()))
                .toList(), lobby.voiceRoomId()).getId();
        lobbies.remove(lobby.code());
        lobby.players().forEach(member -> memberships.remove(member.getId()));
        return outsideLobby(matchId, lobby.voiceRoomId());
    }

    private void checkAvailable(Player player) {
        if (memberships.containsKey(player.getId()) || matchService.findRunningMatch(player) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already in a lobby or match.");
        }
    }

    private void addPlayer(Lobby lobby, Player player) {
        lobby.players().add(player);
        memberships.put(player.getId(), lobby);
    }

    private LobbyStatusDto view(Lobby lobby) {
        List<LobbyPlayerDto> players = lobby.players().stream()
                .map(player -> new LobbyPlayerDto(player.getId(), player.getName()))
                .toList();
        return new LobbyStatusDto(lobby.code(), lobby.hostId(), players, MIN_PLAYERS, MAX_PLAYERS, null, lobby.voiceRoomId());
    }

    private LobbyStatusDto outsideLobby(UUID matchId, UUID voiceRoomId) {
        return new LobbyStatusDto(null, null, List.of(), MIN_PLAYERS, MAX_PLAYERS, matchId, voiceRoomId);
    }
}
