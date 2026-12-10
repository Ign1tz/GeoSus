package com.web.geosus.game;

import com.web.geosus.game.dto.ResponseDtos.AuthResponse;
import com.web.geosus.game.dto.ResponseDtos.PublicMatchState;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.service.AuthService;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.MatchService;
import com.web.geosus.game.service.LobbyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class GameFlowTest {

    @Autowired
    AuthService authService;

    @Autowired
    LobbyService lobbyService;

    @Autowired
    MatchService matchService;

    @Autowired
    GuessService guessService;

    @Test
    void threeLobbyPlayersGetAMatchWithExactlyOneImposter() {
        List<AuthResponse> players = registerPlayers();

        UUID matchId = startLobbyMatch(players);

        assertThat(matchId).isNotNull();
        long imposters = players.stream()
                .filter(p -> matchService.getMatchView(matchId, p.token()).me().role() == Role.IMPOSTER)
                .count();
        assertThat(imposters).isEqualTo(1);
    }

    @Test
    void afterThreeRoundsOfGuessesVotingStarts() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players);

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
        UUID matchId = startLobbyMatch(players);
        AuthResponse current = currentPlayer(matchId, players);
        AuthResponse other = players.stream().filter(p -> p != current).findFirst().orElseThrow();

        assertThatThrownBy(() -> guessService.submitGuess(matchId, other.token(), "Baguette"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void codeSelectsTheLobbyAndLeavingTransfersTheHost() {
        AuthResponse host = register();
        AuthResponse otherHost = register();
        AuthResponse guest = register();
        String code = lobbyService.create(host.token()).code();
        String otherCode = lobbyService.create(otherHost.token()).code();

        assertThat(code).hasSize(6).isNotEqualTo(otherCode);
        assertThatThrownBy(() -> lobbyService.join(guest.token(), "INVALID"))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(lobbyService.join(guest.token(), code).players()).hasSize(2);
        assertThat(lobbyService.join(guest.token(), code).players()).hasSize(2);
        assertThat(lobbyService.status(otherHost.token()).players()).hasSize(1);

        assertThat(lobbyService.leave(host.token()).code()).isNull();
        assertThat(lobbyService.status(guest.token()).hostId()).isEqualTo(guest.id());
        lobbyService.leave(guest.token());
        assertThatThrownBy(() -> lobbyService.join(host.token(), code))
                .isInstanceOf(ResponseStatusException.class);
        lobbyService.leave(otherHost.token());
    }

    // helpers
    private List<AuthResponse> registerPlayers() {
        return List.of(register(), register(), register());
    }

    private AuthResponse register() {
        return authService.register("p-" + UUID.randomUUID().toString().substring(0, 8), "secret");
    }

    private UUID startLobbyMatch(List<AuthResponse> players) {
        AuthResponse host = players.getFirst();
        String code = lobbyService.create(host.token()).code();
        assertThatThrownBy(() -> lobbyService.start(host.token())).isInstanceOf(ResponseStatusException.class);
        lobbyService.join(players.get(1).token(), code.toLowerCase(Locale.ROOT));
        lobbyService.join(players.get(2).token(), code);
        assertThat(lobbyService.status(host.token()).players()).hasSize(3);
        assertThat(lobbyService.status(host.token()).matchId()).isNull();
        assertThatThrownBy(() -> lobbyService.start(players.get(1).token()))
                .isInstanceOf(ResponseStatusException.class);

        UUID roomId = lobbyService.status(host.token()).voiceRoomId();
        assertThat(roomId).isNotNull();
        UUID matchId = lobbyService.start(host.token()).matchId();
        for (AuthResponse player : players) {
            var status = lobbyService.status(player.token());
            assertThat(status.matchId()).isEqualTo(matchId);
            assertThat(status.voiceRoomId()).isEqualTo(roomId);
        }
        return matchId;
    }

    private AuthResponse currentPlayer(UUID matchId, List<AuthResponse> players) {
        UUID currentId = matchService.getMatchView(matchId, players.getFirst().token()).state().currentPlayerId();
        return players.stream().filter(p -> p.id().equals(currentId)).findFirst().orElseThrow();
    }
}
