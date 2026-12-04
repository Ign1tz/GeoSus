package com.web.geosus.game.web;

import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.dto.ResponseDtos.QueueStatusDto;
import com.web.geosus.game.dto.RequestDtos.SubmitGuessRequest;
import com.web.geosus.game.service.GuessService;
import com.web.geosus.game.service.MatchService;
import com.web.geosus.game.service.QueueService;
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

    private final QueueService queueService;
    private final MatchService matchService;
    private final GuessService guessService;

    @PostMapping("/queue")
    public QueueStatusDto joinQueue(@RequestHeader(TOKEN) UUID token) {
        return queueService.joinQueue(token);
    }

    @DeleteMapping("/queue")
    public QueueStatusDto leaveQueue(@RequestHeader(TOKEN) UUID token) {
        return queueService.leaveQueue(token);
    }

    @GetMapping("/queue")
    public QueueStatusDto queueStatus(@RequestHeader(TOKEN) UUID token) {
        return queueService.queueState(token);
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
}
