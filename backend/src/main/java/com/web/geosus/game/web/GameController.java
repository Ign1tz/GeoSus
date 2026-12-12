package com.web.geosus.game.web;

import com.web.geosus.api.ApiLocations;
import com.web.geosus.api.HTTPClient;
import com.web.geosus.game.dto.RequestDtos.SetGameModeRequest;
import com.web.geosus.game.dto.RequestDtos.SubmitGuessRequest;
import com.web.geosus.game.dto.RequestDtos.SubmitImposterGuessRequest;
import com.web.geosus.game.dto.RequestDtos.SubmitVoteRequest;
import com.web.geosus.game.dto.ResponseDtos.LobbyStatusDto;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.service.ApiService;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.LobbyService;
import com.web.geosus.game.service.MatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class GameController {

    private static final String TOKEN = "X-Player-Token";

    private final LobbyService lobbyService;
    private final MatchService matchService;
    private final GuessService guessService;
    private final HTTPClient httpClient;
    private final ApiService apiService;

    // Test-Endpoint: GET /api/map?lat=48.2082&lng=16.3738
    @GetMapping("/map")
    // ohne lat/lng: zufaelliger Ort aus ApiService
    public HTTPClient.MapillaryResponse map(@RequestParam(required = false) Double lat,
                                            @RequestParam(required = false) Double lng,
                                            @RequestParam(defaultValue = "0.005") double delta,
                                            @RequestParam(defaultValue = "1") int limit) {
        if (lat == null || lng == null) {
            ApiService.Location location = apiService.randomLocation();
            lat = location.lat();
            lng = location.lng();
        }
        HTTPClient.MapillaryResponse response = httpClient.findImages(lat, lng, delta, limit);
        //log.debug("Mapillary: {} Bilder um {},{}", response.data() == null ? 0 : response.data().size(), lat, lng);
        return response;
    }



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

    @PutMapping("/lobbies/current/mode")
    public LobbyStatusDto setGameMode(@RequestHeader(TOKEN) UUID token, @RequestBody SetGameModeRequest request) {
        return lobbyService.setGameMode(token, request.gameMode());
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

    @PostMapping("/matches/{matchId}/imposter-guess")
    public MatchViewDto submitImposterGuess(@PathVariable UUID matchId,
                                            @RequestHeader(TOKEN) UUID token,
                                            @RequestBody SubmitImposterGuessRequest request) {
        return matchService.submitImposterGuess(matchId, token, request.location());
    }

    @GetMapping("/locations")
    public List<String> getLocations() {
        return ApiLocations.LOCATIONS.stream().map(ApiService.Location::name).toList();
    }
}
