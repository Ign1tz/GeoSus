package com.web.geosus.game.service;

import com.web.geosus.game.mapper.MatchMapper;
import com.web.geosus.game.dto.ResponseDtos.PlayerMessage;
import com.web.geosus.game.model.entities.GameMatch;
import com.web.geosus.game.model.entities.MatchPlayer;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GameNotifier {

    private final SimpMessagingTemplate messaging;
    private final MatchMapper mapper;

    public void matchFound(List<MatchPlayer> participants) {
        for (MatchPlayer mp : participants) {
            messaging.convertAndSend("/topic/player/" + mp.getPlayer().getToken(),
                    new PlayerMessage("MATCH_FOUND", mapper.mapToPrivatePlayerInfo(mp)));
        }
    }

    public void matchUpdated(GameMatch gameMatch) {
        messaging.convertAndSend("/topic/match/" + gameMatch.getId(), mapper.mapToPublicMatchState(gameMatch));
    }
}
