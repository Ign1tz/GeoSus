package com.web.geosus.game.service;

import com.web.geosus.api.ApiLocations;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.mapper.MatchMapper;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.model.enums.GameMode;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.enums.Role;
import com.web.geosus.game.repository.MatchPlayerRepository;
import com.web.geosus.game.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchService {

    public static final int ROUNDS = 3;

    private static final List<MatchStatus> RUNNING = List.of(MatchStatus.GUESSING, MatchStatus.VOTING, MatchStatus.IMPOSTER_GUESS);

    private final Random random = new SecureRandom();

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final PlayerService playerService;
    private final MatchMapper mapper;
    private final GameNotifier notifier;
    private final ApiService apiService;

    @Transactional
    public GameMatch createMatch(List<Player> players, UUID voiceRoomId, GameMode gameMode) {
        List<Player> turnOrder = new ArrayList<>(players);
        Collections.shuffle(turnOrder, random);
        int imposterIndex = random.nextInt(turnOrder.size());

        ApiService.MatchImages images = apiService.pickMatchImages(gameMode == GameMode.HIDDEN_ROLES);

        GameMatch gameMatch = matchRepository.save(GameMatch.builder()
                .voiceRoomId(voiceRoomId)
                .maxRounds(ROUNDS)
                .imageUrl(images.crewmateImageUrl())
                .crewmateLocation(images.crewmateLocation())
                .imposterImageUrl(images.imposterImageUrl())
                .gameMode(gameMode)
                .build());

        List<MatchPlayer> participants = new ArrayList<>();
        for (int i = 0; i < turnOrder.size(); i++) {
            Role role = i == imposterIndex ? Role.IMPOSTER : Role.CREWMATE;
            participants.add(matchPlayerRepository.save(MatchPlayer.builder()
                    .gameMatch(gameMatch)
                    .player(turnOrder.get(i))
                    .role(role)
                    .turnOrder(i)
                    .build()));
        }

        log.info("Match {} started in mode {}", gameMatch.getId(), gameMode);
        log.info("Match {} imposter: {}", gameMatch.getId(), turnOrder.get(imposterIndex).getName());
        log.info("Match {} crewmate location: {}", gameMatch.getId(), images.crewmateLocation());

        notifier.matchFound(participants);
        notifier.matchUpdated(gameMatch);
        return gameMatch;
    }

    public MatchViewDto getMatchView(UUID matchId, UUID token) {
        Player player = playerService.getPlayerByToken(token);
        GameMatch gameMatch = getMatchById(matchId);
        return mapper.mapToMatchViewDto(gameMatch, participatingPlayer(gameMatch, player));
    }

    public GameMatch getMatchById(UUID matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found."));
    }

    // player participating in match, if not found he is not part of game
    public MatchPlayer participatingPlayer(GameMatch gameMatch, Player player) {
        return matchPlayerRepository.findByGameMatchIdAndPlayerId(gameMatch.getId(), player.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not in match."));
    }

    public boolean isFinished(UUID matchId) {
        return getMatchById(matchId).getStatus() == MatchStatus.FINISHED;
    }

    public MatchPlayer findRunningMatch(Player player) {
        return matchPlayerRepository.findFirstByPlayerIdAndGameMatchStatusIn(player.getId(), RUNNING).orElse(null);
    }


    @Transactional
    public MatchViewDto submitVote(UUID matchId, UUID token, UUID targetPlayerId) {
        Player player = playerService.getPlayerByToken(token);
        GameMatch match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found."));

        MatchPlayer voter = participatingPlayer(match, player);

        if (match.getStatus() != MatchStatus.VOTING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Voting is not open.");
        }

        if (voter.getVotedForPlayerId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already voted.");
        }

        if (targetPlayerId == null ||
                matchPlayerRepository.findByGameMatchIdAndPlayerId(matchId, targetPlayerId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid vote target.");
        }

        if (player.getId().equals(targetPlayerId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "You cannot vote for yourself.");
        }

        voter.setVotedForPlayerId(targetPlayerId);

        List<MatchPlayer> participants = matchPlayerRepository.findByGameMatchIdOrderByTurnOrderAsc(matchId);

        boolean allVoted = participants.stream()
                .allMatch(participant -> participant.getVotedForPlayerId() != null);

        if (allVoted) {
            Map<UUID, Integer> votesPerPlayer = new HashMap<>();

            for (MatchPlayer participant : participants) {
                votesPerPlayer.merge(participant.getVotedForPlayerId(), 1, Integer::sum);
            }

            int mostVotes = Collections.max(votesPerPlayer.values());
            List<UUID> playersWithMostVotes = votesPerPlayer.entrySet().stream()
                    .filter(entry -> entry.getValue() == mostVotes)
                    .map(Map.Entry::getKey)
                    .toList();

            if (playersWithMostVotes.size() == 1) {
                match.setEliminatedPlayerId(playersWithMostVotes.getFirst());
            }

            match.setStatus(MatchStatus.IMPOSTER_GUESS);
            log.info("Match {} imposter guessing location", match.getId());
        }

        notifier.matchUpdated(match);
        return mapper.mapToMatchViewDto(match, voter);
    }

    @Transactional
    public MatchViewDto submitImposterGuess(UUID matchId, UUID token, String location) {
        Player player = playerService.getPlayerByToken(token);
        GameMatch match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found."));

        MatchPlayer guesser = participatingPlayer(match, player);

        if (match.getStatus() != MatchStatus.IMPOSTER_GUESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Imposter guess is not open.");
        }
        if (guesser.getRole() != Role.IMPOSTER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the imposter can guess the location.");
        }

        String guess = location == null ? "" : location.strip();
        boolean known = ApiLocations.LOCATIONS.stream().anyMatch(l -> l.name().equals(guess));
        if (!known) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown location.");
        }

        match.setImposterLocationGuess(guess);
        match.setStatus(MatchStatus.FINISHED);
        log.info("Match {} imposter guessed {} (actual: {})", match.getId(), guess, match.getCrewmateLocation());

        notifier.matchUpdated(match);
        return mapper.mapToMatchViewDto(match, guesser);
    }
}
