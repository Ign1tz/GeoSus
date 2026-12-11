package com.web.geosus.game.web;

import com.web.geosus.game.dto.RequestDtos;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.dto.ResponseDtos.LobbyStatusDto;
import com.web.geosus.game.dto.RequestDtos.SubmitGuessRequest;
import com.web.geosus.game.dto.RequestDtos.SubmitVoteRequest;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.MatchService;
import com.web.geosus.game.service.LobbyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GameController {

    private static final String TOKEN = "X-Player-Token";

    private final LobbyService lobbyService;
    private final MatchService matchService;
    private final GuessService guessService;

    @PostMapping("/lobbies")
    public LobbyStatusDto createLobby(@RequestHeader(TOKEN) UUID token) {
        return lobbyService.create(token);
    }

    @PostMapping("/lobbies/{code}/join")
    public LobbyStatusDto joinLobby(@RequestHeader(TOKEN) UUID token, @PathVariable String code) {
        return lobbyService.join(token, code);
    }

    @PostMapping("/lobbies/current/start")
    public LobbyStatusDto startMatch(@RequestHeader(TOKEN) UUID token) {
        return lobbyService.start(token);
    }

    @DeleteMapping("/lobbies/current")
    public LobbyStatusDto leaveLobby(@RequestHeader(TOKEN) UUID token) {
        return lobbyService.leave(token);
    }

    @GetMapping("/lobbies/current")
    public LobbyStatusDto lobbyStatus(@RequestHeader(TOKEN) UUID token) {
        return lobbyService.status(token);
    }

    @GetMapping("/matches/{matchId}")
    public MatchViewDto getMatch(@PathVariable UUID matchId, @RequestHeader(TOKEN) UUID token) {
        return matchService.getMatchView(matchId, token);
    }

    @PostMapping("/matches/{matchId}/guesses")
    public MatchViewDto submitGuess(@PathVariable UUID matchId,
                                   @RequestHeader(TOKEN) UUID token,
                                   @RequestBody SubmitGuessRequest request) {
        return guessService.submitGuess(matchId, token, request.text());
    }

    @PostMapping("/matches/{matchId}/votes")
    public MatchViewDto submitVote(@PathVariable UUID matchId,
                                   @RequestHeader(TOKEN) UUID token,
                                   @RequestBody SubmitVoteRequest request) {
        return matchService.submitVote(matchId, token, request.targetPlayerId());
    }
}
