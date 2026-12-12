package com.web.geosus.game.dto;

import com.web.geosus.game.model.enums.GameMode;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResponseDtos {

    public record AuthResponse(UUID id, String name, UUID token) { }

    public record LobbyPlayerDto(UUID id, String name) { }

    public record LobbyStatusDto(String code, UUID hostId, List<LobbyPlayerDto> players,
                                 int minPlayers, int maxPlayers, UUID matchId, UUID voiceRoomId, GameMode gameMode) { }

    public record MatchPlayerDto(UUID id, String name, int turnOrder) { }

    public record GuessDto(UUID playerId, String playerName, int round, String text) { }

    // public information, no roles and images
    public record PublicMatchState(
            UUID matchId,
            GameMode gameMode,
            MatchStatus status,
            int currentRound,
            int maxRounds,
            UUID currentPlayerId,
            List<MatchPlayerDto> players,
            List<GuessDto> guesses,
            int votesCast,
            VoteResultDto voteResult
    ) {
    }

    // private info for player with role and image
    // role null for HIDDEN_ROLES mode, imageUrl in other mode for imposter
    public record PrivatePlayerInfo(UUID matchId, UUID playerId, Role role, String imageUrl, boolean hasVoted, UUID votedForPlayerId) {
    }

    // whole match info (public + private for player)
    public record MatchViewDto(PublicMatchState state, PrivatePlayerInfo me) {
    }

    public record PlayerMessage(String type, Object payload) {
    }

    public record VoteResultDto(UUID eliminatedPlayerId, UUID imposterPlayerId, Role winner,
                                String crewmateLocation, String imposterLocationGuess,
                                boolean imposterGuessedLocation) {

    }
}
