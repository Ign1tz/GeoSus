package com.web.geosus.game.mapper;

import com.web.geosus.game.dto.ResponseDtos.*;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.enums.GameMode;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.repository.GuessRepository;
import com.web.geosus.game.repository.MatchPlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MatchMapper {

    private final MatchPlayerRepository matchPlayerRepository;
    private final GuessRepository guessRepository;

    public MatchViewDto mapToMatchViewDto(GameMatch gameMatch, MatchPlayer participatingPlayer) {
        return new MatchViewDto(mapToPublicMatchState(gameMatch), mapToPrivatePlayerInfo(participatingPlayer));
    }

    public PublicMatchState mapToPublicMatchState(GameMatch gameMatch) {
        List<MatchPlayer> participants = matchPlayerRepository.findByGameMatchIdOrderByTurnOrderAsc(gameMatch.getId());

        UUID currentPlayerId = gameMatch.getStatus() == MatchStatus.GUESSING
                ? participants.get(gameMatch.getCurrentTurn()).getPlayer().getId()
                : null;

        List<MatchPlayerDto> players = participants.stream()
                .map(mp -> new MatchPlayerDto(mp.getPlayer().getId(), mp.getPlayer().getName(), mp.getTurnOrder()))
                .toList();
        List<GuessDto> guesses = guessRepository.findByGameMatchIdOrderByIdAsc(gameMatch.getId()).stream()
                .map(c -> new GuessDto(c.getPlayer().getId(), c.getPlayer().getName(), c.getRound(), c.getText()))
                .toList();

        int votesCast = (int) participants.stream()
                .filter(player -> player.getVotedForPlayerId() != null)
                .count();

        VoteResultDto voteResult = null;

        if (gameMatch.getStatus() == MatchStatus.FINISHED) {
            UUID imposterPlayerId = participants.stream()
                    .filter(participant -> participant.getRole() == Role.IMPOSTER)
                    .map(participant -> participant.getPlayer().getId())
                    .findFirst()
                    .orElseThrow();

            UUID eliminatedPlayerId = gameMatch.getEliminatedPlayerId();
            boolean imposterCaught = imposterPlayerId.equals(eliminatedPlayerId);
            boolean guessedLocation = gameMatch.getCrewmateLocation() != null
                    && gameMatch.getCrewmateLocation().equals(gameMatch.getImposterLocationGuess());
            Role winner = imposterCaught && !guessedLocation
                    ? Role.CREWMATE
                    : Role.IMPOSTER;

            voteResult = new VoteResultDto(eliminatedPlayerId, imposterPlayerId, winner,
                    gameMatch.getCrewmateLocation(), gameMatch.getImposterLocationGuess(), guessedLocation);
        }

        return new PublicMatchState(gameMatch.getId(), gameMatch.getGameMode(), gameMatch.getStatus(), gameMatch.getCurrentRound(),
                gameMatch.getMaxRounds(), currentPlayerId, players, guesses, votesCast, voteResult);
    }

    public PrivatePlayerInfo mapToPrivatePlayerInfo(MatchPlayer matchPlayer) {
        GameMatch gameMatch = matchPlayer.getGameMatch();
        boolean imposter = matchPlayer.getRole() == Role.IMPOSTER;
        // BLIND_IMPOSTER: imposter sees no image
        String image = !imposter ? gameMatch.getImageUrl()
                : gameMatch.getGameMode() == GameMode.BLURRED ? gameMatch.getImageUrl()
                : gameMatch.getImposterImageUrl();
        // HIDDEN_ROLES: reveal role when voting over
        boolean roleRevealed = !gameMatch.getGameMode().hidesRoles()
                || gameMatch.getStatus() == MatchStatus.IMPOSTER_GUESS
                || gameMatch.getStatus() == MatchStatus.FINISHED;
        Role role = roleRevealed ? matchPlayer.getRole() : null;
        return new PrivatePlayerInfo(gameMatch.getId(), matchPlayer.getPlayer().getId(), role, image,  matchPlayer.getVotedForPlayerId() != null, matchPlayer.getVotedForPlayerId());
    }
}
