package com.web.geosus.game.service;

import com.web.geosus.game.mapper.MatchMapper;
import com.web.geosus.game.dto.ResponseDtos.MatchViewDto;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.enums.MatchStatus;
import com.web.geosus.game.model.entities.Player;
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

    private static final List<MatchStatus> RUNNING = List.of(MatchStatus.GUESSING, MatchStatus.VOTING);

    private final Random random = new SecureRandom();

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final PlayerService playerService;
    private final MatchMapper mapper;
    private final GameNotifier notifier;
    private final ApiService apiService;

    @Transactional
    public GameMatch createMatch(List<Player> players, UUID voiceRoomId) {
        List<Player> turnOrder = new ArrayList<>(players);
        Collections.shuffle(turnOrder, random);
        int imposterIndex = random.nextInt(turnOrder.size());

        ApiService.MatchImages images = apiService.pickMatchImages();

        GameMatch gameMatch = matchRepository.save(GameMatch.builder()
                .voiceRoomId(voiceRoomId)
                .maxRounds(ROUNDS)
                .imageUrl(images.crewmateImageUrl())
                .imposterImageUrl(images.imposterImageUrl())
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

        log.info("Match {} started", gameMatch.getId());
        log.info("Match {} imposter: {}", gameMatch.getId(), turnOrder.get(imposterIndex).getName());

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

            match.setStatus(MatchStatus.FINISHED);
        }

        return mapper.mapToMatchViewDto(match, voter);
    }
}
