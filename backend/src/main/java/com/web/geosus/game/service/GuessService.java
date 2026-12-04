package com.web.geosus.game.service;

import com.web.geosus.game.mapper.MatchMapper;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.model.entities.Guess;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.repository.GuessRepository;
import com.web.geosus.game.repository.MatchPlayerRepository;
import com.web.geosus.game.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuessService {

    public static final int MAX_GUESS_LENGTH = 50;

    private final GuessRepository guessRepository;
    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final PlayerService playerService;
    private final MatchService matchService;
    private final MatchMapper mapper;
    private final GameNotifier notifier;

    public synchronized MatchViewDto submitGuess(UUID matchId, UUID token, String text) {
        Player player = playerService.getPlayerByToken(token);
        GameMatch gameMatch = matchService.getMatchById(matchId);
        MatchPlayer playerInMatch = matchService.participatingPlayer(gameMatch, player);

        String guessText = text == null ? "" : text.strip();

        if (guessText.isEmpty() || guessText.length() > MAX_GUESS_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid guess.");
        }
        if (gameMatch.getStatus() != MatchStatus.GUESSING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Guessing is over.");
        }
        if (playerInMatch.getTurnOrder() != gameMatch.getCurrentTurn()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Not your turn.");
        }

        final Guess guess = Guess.builder()
                .gameMatch(gameMatch)
                .player(player)
                .round(gameMatch.getCurrentRound())
                .text(guessText)
                .build();

        guessRepository.save(guess);

        log.debug("Match {} guess by {}: {}", gameMatch.getId(), player.getName(), guessText);
        nextTurn(gameMatch);
        gameMatch = matchRepository.save(gameMatch);

        notifier.matchUpdated(gameMatch);

        return mapper.mapToMatchViewDto(gameMatch, playerInMatch);
    }

    private void nextTurn(GameMatch gameMatch) {
        int playerCount = matchPlayerRepository.findByGameMatchIdOrderByTurnOrderAsc(gameMatch.getId()).size();

        if (gameMatch.getCurrentTurn() + 1 < playerCount) {
            gameMatch.setCurrentTurn(gameMatch.getCurrentTurn() + 1);
        } else if (gameMatch.getCurrentRound() < gameMatch.getMaxRounds()) {
            gameMatch.setCurrentTurn(0);
            gameMatch.setCurrentRound(gameMatch.getCurrentRound() + 1);
        } else {
            gameMatch.setCurrentTurn(0);
            gameMatch.setStatus(MatchStatus.VOTING);
            log.info("Match {} voting", gameMatch.getId());
            // TODO: Voting
        }
    }
}
