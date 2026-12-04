package com.web.geosus.game.service;

import com.web.geosus.game.dto.ResponseDtos.QueueStatusDto;
import com.web.geosus.game.model.entities.MatchPlayer;
import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.model.entities.QueueEntry;
import com.web.geosus.game.repository.QueueEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueueService {

    public static final int MATCH_SIZE = 3;

    private final QueueEntryRepository queueRepository;
    private final PlayerService playerService;
    private final MatchService matchService;

    public synchronized QueueStatusDto joinQueue(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        if (matchService.findRunningMatch(player) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already in match.");
        }
        if (queueRepository.findByPlayerId(player.getId()).isEmpty()) {
            queueRepository.save(QueueEntry.builder().player(player).build());
            log.debug("Queued: {}", player.getName());
        }
        createMatchIfEnoughPlayers();
        return queueState(player);
    }

    public synchronized QueueStatusDto leaveQueue(UUID token) {
        Player player = playerService.getPlayerByToken(token);
        queueRepository.findByPlayerId(player.getId()).ifPresent(queueRepository::delete);
        return queueState(player);
    }

    public synchronized QueueStatusDto queueState(UUID token) {
        return queueState(playerService.getPlayerByToken(token));
    }

    private void createMatchIfEnoughPlayers() {
        List<QueueEntry> waiting = queueRepository.findAllByOrderByJoinedAtAscIdAsc();
        if (waiting.size() < MATCH_SIZE) {
            return;
        }
        List<QueueEntry> chosen = waiting.subList(0, MATCH_SIZE);
        queueRepository.deleteAll(chosen);
        matchService.createMatch(chosen.stream().map(QueueEntry::getPlayer).toList());
    }

    private QueueStatusDto queueState(Player player) {
        boolean inQueue = queueRepository.findByPlayerId(player.getId()).isPresent();
        MatchPlayer running = matchService.findRunningMatch(player);
        UUID matchId = running == null ? null : running.getGameMatch().getId();
        return new QueueStatusDto(inQueue, (int) queueRepository.count(), MATCH_SIZE, matchId);
    }
}
