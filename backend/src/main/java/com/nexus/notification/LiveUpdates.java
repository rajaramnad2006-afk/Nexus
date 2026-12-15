package com.nexus.notification;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket endpoint. The client sends its JWT as the first message
 * (not in the URL, where it would be written to access logs).
 */
@Component
public class LiveUpdates extends TextWebSocketHandler {
    private record Client(Long userId, WebSocketSession session) { }

    private final Map<String, Client> clients = new ConcurrentHashMap<>();
    private final JwtDecoder decoder;
    private final JsonMapper json;

    public LiveUpdates(JwtDecoder decoder, JsonMapper json) {
        this.decoder = decoder;
        this.json = json;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            Long userId = Long.valueOf(decoder.decode(message.getPayload()).getSubject());
            clients.put(session.getId(),
                    new Client(userId, new ConcurrentWebSocketSessionDecorator(session, 5_000, 65_536)));
        } catch (Exception e) {
            session.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        clients.remove(session.getId());
    }

    /** Best effort: a broken socket must never fail a workflow. */
    public void send(Long userId, Map<String, Object> payload) {
        TextMessage message = new TextMessage(json.writeValueAsString(payload));
        clients.forEach((id, client) -> {
            if (!client.userId().equals(userId)) return;
            try {
                client.session().sendMessage(message);
            } catch (Exception e) {
                clients.remove(id);
            }
        });
    }
}
