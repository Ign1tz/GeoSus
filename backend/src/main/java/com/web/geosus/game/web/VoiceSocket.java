package com.web.geosus.game.web;

import com.web.geosus.game.model.entities.Player;
import com.web.geosus.game.service.LobbyService;
import com.web.geosus.game.service.PlayerService;
import com.web.geosus.game.service.VoiceIceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VoiceSocket extends TextWebSocketHandler {

    private final ObjectMapper json;
    private final LobbyService lobbies;
    private final PlayerService players;
    private final VoiceIceService ice;
    private final Map<String, Connection> connections = new HashMap<>();

    private record VoicePeer(String id, String name) { }

    private record Connection(WebSocketSession socket, UUID room, UUID token, UUID playerId, String name) {
        VoicePeer peer() {
            return new VoicePeer(socket.getId(), name);
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setTextMessageSizeLimit(64 * 1024);
    }

    @Override
    protected synchronized void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        try {
            JsonNode data = json.readTree(message.getPayload());
            String type = data.path("type").asString("");
            Connection sender = connections.get(session.getId());
            if (sender == null && "join".equals(type)) {
                join(session, UUID.fromString(data.path("token").asString("")));
                return;
            }
            if (sender == null || !canSignal(sender)) {
                session.close(CloseStatus.POLICY_VIOLATION.withReason("Join a game lobby to use voice chat."));
                return;
            }
            relay(sender, type, data);
        } catch (ResponseStatusException | IllegalArgumentException | JacksonException error) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Voice chat access denied."));
        }
    }

    private void join(WebSocketSession session, UUID token) throws IOException {
        Player player = players.getPlayerByToken(token);
        UUID room = lobbies.status(token).voiceRoomId();
        if (room == null) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Join a game lobby to use voice chat."));
            return;
        }

        for (Connection connection : connections.values().stream().toList()) {
            if (connection.playerId().equals(player.getId())) {
                disconnect(connection.socket());
                connection.socket().close(CloseStatus.NORMAL.withReason("Voice chat moved to another tab."));
            }
        }
        var peers = connections.values().stream()
                .filter(peer -> room.equals(peer.room()) && canSignal(peer))
                .toList();
        Connection joining = new Connection(session, room, token, player.getId(), player.getName());
        connections.put(session.getId(), joining);
        send(session, Map.of("type", "ready", "peers", peers.stream().map(Connection::peer).toList(),
                "ice", ice.configuration(player.getId())));
        peers.forEach(peer -> send(peer.socket(), Map.of("type", "joined", "peer", joining.peer())));
    }

    private void relay(Connection sender, String type, JsonNode data) {
        if (!"description".equals(type) && !"candidate".equals(type)) {
            return;
        }
        Connection target = connections.get(data.path("to").asString(""));
        JsonNode payload = data.path("payload");
        if (target != null && target != sender && target.room().equals(sender.room())
                && payload.isObject() && canSignal(target)) {
            send(target.socket(), Map.of("type", type, "from", sender.socket().getId(), "payload", payload));
        }
    }

    private boolean canSignal(Connection peer) {
        try {
            return peer.room().equals(lobbies.status(peer.token()).voiceRoomId());
        } catch (ResponseStatusException error) {
            return false;
        }
    }

    @Override
    public synchronized void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        disconnect(session);
    }

    private void disconnect(WebSocketSession session) {
        Connection departing = connections.remove(session.getId());
        if (departing == null) {
            return;
        }
        connections.values().stream()
                .filter(peer -> peer.room().equals(departing.room()))
                .toList()
                .forEach(peer -> send(peer.socket(), Map.of("type", "left", "from", session.getId())));
    }

    private void send(WebSocketSession session, Map<String, ?> message) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(json.writeValueAsString(message)));
            }
        } catch (IOException error) {
            try {
                session.close(CloseStatus.SERVER_ERROR);
            } catch (IOException ignored) {
                // Transport is already unavailable.
            }
        }
    }
}
