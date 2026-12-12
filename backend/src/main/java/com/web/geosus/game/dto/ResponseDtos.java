package com.web.geosus.game.dto;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResponseDtos {

    public record AuthResponse(UUID id, String name, UUID token) { }

    public record LobbyPlayerDto(UUID id, String name) { }

    public record LobbyStatusDto(String code, UUID hostId, List<LobbyPlayerDto> players,
                                 int minPlayers, int maxPlayers, UUID matchId, UUID voiceRoomId) { }

    public record MatchPlayerDto(UUID id, String name, int turnOrder) { }

    public record GuessDto(UUID playerId, String playerName, int round, String text) { }

    // public information, no roles and images
    public record PublicMatchState(
            UUID matchId,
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
    public record PrivatePlayerInfo(UUID matchId, UUID playerId, Role role, String imageUrl, boolean hasVoted, UUID votedForPlayerId) {
    }

    // whole match info (public + private for player)
    public record MatchViewDto(PublicMatchState state, PrivatePlayerInfo me) {
    }

    public record PlayerMessage(String type, Object payload) {
    }

    public record VoteResultDto(UUID eliminatedPlayerId, UUID imposterPlayerId, Role winner) {

    }
}
