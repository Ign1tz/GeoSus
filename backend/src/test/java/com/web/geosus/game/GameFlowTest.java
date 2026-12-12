package com.web.geosus.game;

import com.web.geosus.game.dto.ResponseDtos.AuthResponse;
import com.web.geosus.game.dto.ResponseDtos.PublicMatchState;
import com.web.geosus.game.model.enums.GameMode;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.service.*;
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
import static org.mockito.ArgumentMatchers.anyBoolean;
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
        when(apiService.pickMatchImages(anyBoolean())).thenAnswer(invocation -> new ApiService.MatchImages(
                "https://img/crewmate.jpg", "Wien",
                invocation.<Boolean>getArgument(0) ? "https://img/imposter.jpg" : null));
    }

    @Test
    void hiddenRolesExactlyOnePlayerGetsAnotherImageAndNobodySeesARole() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players, GameMode.HIDDEN_ROLES);

        long imposterImages = players.stream()
                .map(p -> matchService.getMatchView(matchId, p.token()).me())
                .peek(me -> assertThat(me.role()).isNull())
                .filter(me -> me.imageUrl().equals("https://img/imposter.jpg"))
                .count();
        assertThat(imposterImages).isEqualTo(1);
        assertThat(matchService.getMatchView(matchId, players.getFirst().token()).state().gameMode())
                .isEqualTo(GameMode.HIDDEN_ROLES);
    }

    @Test
    void blurredModeEveryoneKnowsRoleAndSeesTheSameImage() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players, GameMode.BLURRED);

        long imposters = 0;
        for (AuthResponse p : players) {
            var me = matchService.getMatchView(matchId, p.token()).me();
            assertThat(me.role()).isNotNull();
            assertThat(me.imageUrl()).isEqualTo("https://img/crewmate.jpg");
            if (me.role() == Role.IMPOSTER) imposters++;
        }
        assertThat(imposters).isEqualTo(1);
    }

    @Test
    void blindImposterKnowsRoleAndSeesNoImage() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players, GameMode.BLIND_IMPOSTER);

        long imposters = 0;
        for (AuthResponse p : players) {
            var me = matchService.getMatchView(matchId, p.token()).me();
            assertThat(me.role()).isNotNull();
            if (me.role() == Role.IMPOSTER) {
                imposters++;
                assertThat(me.imageUrl()).isNull();
            } else {
                assertThat(me.imageUrl()).isEqualTo("https://img/crewmate.jpg");
            }
        }
        assertThat(imposters).isEqualTo(1);
    }

    @Test
    void onlyTheHostCanChangeTheGameMode() {
        List<AuthResponse> players = registerPlayers();
        String code = lobbyService.create(players.getFirst().token()).code();
        lobbyService.join(players.get(1).token(), code);

        assertThat(lobbyService.status(players.getFirst().token()).gameMode()).isEqualTo(GameMode.HIDDEN_ROLES);
        assertThatThrownBy(() -> lobbyService.setGameMode(players.get(1).token(), GameMode.BLIND_IMPOSTER))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(lobbyService.setGameMode(players.getFirst().token(), GameMode.BLIND_IMPOSTER).gameMode())
                .isEqualTo(GameMode.BLIND_IMPOSTER);
        lobbyService.leave(players.get(1).token());
        lobbyService.leave(players.getFirst().token());
    }

    @Test
    void hiddenRoleIsRevealedForTheFinalGuessAndCorrectGuessWins() {
        List<AuthResponse> players = registerPlayers();
        UUID matchId = startLobbyMatch(players, GameMode.HIDDEN_ROLES);
        for (int i = 0; i < players.size() * 3; i++) {
            guessService.submitGuess(matchId, currentPlayer(matchId, players).token(), "Baguette");
        }
        AuthResponse imposter = players.stream()
                .filter(p -> matchService.getMatchView(matchId, p.token()).me().imageUrl().equals("https://img/imposter.jpg"))
                .findFirst().orElseThrow();
        for (AuthResponse p : players) {
            UUID target = p == imposter ? players.stream().filter(o -> o != imposter).findFirst().orElseThrow().id() : imposter.id();
            matchService.submitVote(matchId, p.token(), target);
        }

        var view = matchService.getMatchView(matchId, imposter.token());
        assertThat(view.state().status()).isEqualTo(MatchStatus.IMPOSTER_GUESS);
        assertThat(view.me().role()).isEqualTo(Role.IMPOSTER);

        matchService.submitImposterGuess(matchId, imposter.token(), "Wien");
        var result = matchService.getMatchView(matchId, imposter.token()).state().voteResult();
        assertThat(result.eliminatedPlayerId()).isEqualTo(imposter.id());
        assertThat(result.imposterGuessedLocation()).isTrue();
        assertThat(result.winner()).isEqualTo(Role.IMPOSTER);

        String code = null;
        for (AuthResponse p : players) {
            var lobby = lobbyService.status(p.token());
            assertThat(lobby.matchId()).isNull();
            assertThat(lobby.code()).isNotNull();
            assertThat(lobby.players()).hasSize(players.size());
            if (code != null) assertThat(lobby.code()).isEqualTo(code);
            code = lobby.code();
        }
        UUID secondMatch = lobbyService.start(players.getFirst().token()).matchId();
        assertThat(secondMatch).isNotNull().isNotEqualTo(matchId);
    }

    @Test
    void nobodyCanJoinALobbyWhileItsMatchIsRunning() {
        List<AuthResponse> players = registerPlayers();
        String code = lobbyService.create(players.getFirst().token()).code();
        lobbyService.join(players.get(1).token(), code);
        lobbyService.join(players.get(2).token(), code);
        lobbyService.start(players.getFirst().token());

        AuthResponse latecomer = register();
        assertThatThrownBy(() -> lobbyService.join(latecomer.token(), code))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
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
        return startLobbyMatch(players, GameMode.HIDDEN_ROLES);
    }

    private UUID startLobbyMatch(List<AuthResponse> players, GameMode gameMode) {
        AuthResponse host = players.getFirst();
        String code = lobbyService.create(host.token()).code();
        lobbyService.setGameMode(host.token(), gameMode);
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
