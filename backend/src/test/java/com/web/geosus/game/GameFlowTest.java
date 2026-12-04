package com.web.geosus.game;

import com.web.geosus.game.dto.ResponseDtos.AuthResponse;
import com.web.geosus.game.dto.ResponseDtos.PublicMatchState;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.service.AuthService;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.MatchService;
import com.web.geosus.game.service.QueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class GameFlowTest {

    @Autowired
    AuthService authService;

    @Autowired
    QueueService queueService;

    @Autowired
    MatchService matchService;

    @Autowired
    GuessService guessService;

    @Test
    void threeQueuedPlayersGetAMatchWithExactlyOneImposter() {
        List<AuthResponse> players = registerPlayers();

        UUID matchId = queueAll(players);

        assertThat(matchId).isNotNull();
        long imposters = players.stream()
                .filter(p -> matchService.getMatchView(matchId, p.token()).me().role() == Role.IMPOSTER)
                .count();
        assertThat(imposters).isEqualTo(1);
    }

    @Test
    void afterThreeRoundsOfGuessesVotingStarts() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = queueAll(players);

        for (int i = 0; i < 9; i++) {
            guessService.submitGuess(matchId, currentPlayer(matchId, players).token(), "Baguette");
        }

        PublicMatchState state = matchService.getMatchView(matchId, players.getFirst().token()).state();
        assertThat(state.status()).isEqualTo(MatchStatus.VOTING);
        assertThat(state.guesses()).hasSize(9);
    }

    @Test
    void onlyThePlayerOnTurnCanGuess() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = queueAll(players);
        AuthResponse current = currentPlayer(matchId, players);
        AuthResponse other = players.stream().filter(p -> p != current).findFirst().orElseThrow();

        assertThatThrownBy(() -> guessService.submitGuess(matchId, other.token(), "Baguette"))
                .isInstanceOf(ResponseStatusException.class);
    }

    // helpers
    private List<AuthResponse> registerPlayers() {
        return List.of(register(), register(), register());
    }

    private AuthResponse register() {
        return authService.register("p-" + UUID.randomUUID().toString().substring(0, 8), "secret");
    }

    private UUID queueAll(List<AuthResponse> players) {
        UUID matchId = null;
        for (AuthResponse p : players) {
            matchId = queueService.joinQueue(p.token()).matchId();
        }
        return matchId;
    }

    private AuthResponse currentPlayer(UUID matchId, List<AuthResponse> players) {
        UUID currentId = matchService.getMatchView(matchId, players.getFirst().token()).state().currentPlayerId();
        return players.stream().filter(p -> p.id().equals(currentId)).findFirst().orElseThrow();
    }
}
