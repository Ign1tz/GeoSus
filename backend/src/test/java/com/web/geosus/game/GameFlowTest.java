package com.web.geosus.game;

import com.web.geosus.game.dto.ResponseDtos.AuthResponse;
import com.web.geosus.game.dto.ResponseDtos.PublicMatchState;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.service.ApiService;
import com.web.geosus.game.service.AuthService;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.MatchService;
import com.web.geosus.game.service.LobbyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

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

    // keine echten Mapillary-Aufrufe im Test
    @MockitoBean
    ApiService apiService;

    @BeforeEach
    void stubImages() {
        when(apiService.pickMatchImages())
                .thenReturn(new ApiService.MatchImages("https://img/crewmate.jpg", "https://img/imposter.jpg"));
    }

    @Test
    void crewmatesShareOneImageAndImposterGetsAnother() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players);

        for (AuthResponse p : players) {
            var me = matchService.getMatchView(matchId, p.token()).me();
            String expected = me.role() == Role.IMPOSTER ? "https://img/imposter.jpg" : "https://img/crewmate.jpg";
            assertThat(me.imageUrl()).isEqualTo(expected);
        }
    }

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

    @ParameterizedTest
    @ValueSource(ints = {3, 4, 5})
    void afterThreeRoundsOfGuessesVotingStarts(int playerCount) {
        List<AuthResponse> players = IntStream.range(0, playerCount).mapToObj(i -> register()).toList();
        UUID matchId = startLobbyMatch(players);

        for (int i = 0; i < playerCount * 3; i++) {
            guessService.submitGuess(matchId, currentPlayer(matchId, players).token(), "Baguette");
        }

        PublicMatchState state = matchService.getMatchView(matchId, players.getFirst().token()).state();
        assertThat(state.status()).isEqualTo(MatchStatus.VOTING);
        assertThat(state.guesses()).hasSize(playerCount * 3);
        for (int round = 1; round <= 3; round++) {
            int currentRound = round;
            assertThat(state.guesses().stream().filter(guess -> guess.round() == currentRound)
                    .map(guess -> guess.playerId()).toList())
                    .containsExactlyInAnyOrderElementsOf(players.stream().map(AuthResponse::id).toList());
        }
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

    @Test
    void lobbyRejectsASixthPlayer() {
        AuthResponse host = register();
        var lobby = lobbyService.create(host.token());
        assertThat(lobby.minPlayers()).isEqualTo(3);
        assertThat(lobby.maxPlayers()).isEqualTo(5);

        for (int i = 0; i < 4; i++) {
            lobbyService.join(register().token(), lobby.code());
        }
        AuthResponse extra = register();
        assertThatThrownBy(() -> lobbyService.join(extra.token(), lobby.code()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(lobbyService.status(host.token()).players()).hasSize(5);
        assertThat(lobbyService.status(extra.token()).code()).isNull();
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
        assertThatThrownBy(() -> lobbyService.start(host.token())).isInstanceOf(ResponseStatusException.class);
        for (AuthResponse player : players.subList(2, players.size())) {
            lobbyService.join(player.token(), code);
        }
        assertThat(lobbyService.status(host.token()).players()).hasSize(players.size());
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
