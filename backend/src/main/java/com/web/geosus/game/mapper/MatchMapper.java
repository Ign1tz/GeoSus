package com.web.geosus.game.mapper;

import com.web.geosus.game.dto.ResponseDtos;
import com.web.geosus.game.dto.ResponseDtos.GuessDto;
import com.web.geosus.game.dto.ResponseDtos.MatchPlayerDto;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.dto.ResponseDtos.PrivatePlayerInfo;
import com.web.geosus.game.dto.ResponseDtos.PublicMatchState;
import com.web.geosus.game.dto.ResponseDtos.VoteResultDto;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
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
            Role winner = imposterPlayerId.equals(eliminatedPlayerId)
                    ? Role.CREWMATE
                    : Role.IMPOSTER;

            voteResult = new VoteResultDto(eliminatedPlayerId, imposterPlayerId, winner);
        }

        return new PublicMatchState(gameMatch.getId(), gameMatch.getStatus(), gameMatch.getCurrentRound(),
                gameMatch.getMaxRounds(), currentPlayerId, players, guesses, votesCast, voteResult);
    }

    public PrivatePlayerInfo mapToPrivatePlayerInfo(MatchPlayer matchPlayer) {
        GameMatch gameMatch = matchPlayer.getGameMatch();
        String image = matchPlayer.getRole() == Role.IMPOSTER ? gameMatch.getImposterImageUrl() : gameMatch.getImageUrl();
        return new PrivatePlayerInfo(gameMatch.getId(), matchPlayer.getPlayer().getId(), matchPlayer.getRole(), image,  matchPlayer.getVotedForPlayerId() != null, matchPlayer.getVotedForPlayerId());
    }
}
