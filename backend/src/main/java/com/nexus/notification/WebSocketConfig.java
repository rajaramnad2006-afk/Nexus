package com.nexus.notification;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final LiveUpdates handler;

    public WebSocketConfig(LiveUpdates handler) { this.handler = handler; }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // any origin is acceptable because nothing is sent until a valid token arrives (no cookies)
        registry.addHandler(handler, "/ws").setAllowedOriginPatterns("*");
    }
}
