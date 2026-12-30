package com.teamchat.teamchat;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Configuration
@EnableWebSocket
public class ChatWebSocketConfig implements WebSocketConfigurer {

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new RelayHandler(true, true), "/chat").setAllowedOrigins("*");
        registry.addHandler(new RelayHandler(false, false), "/signal").setAllowedOrigins("*");
    }

    @Bean
    public ServletServerContainerFactoryBean createWebSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(65536);
        return container;
    }

    static class RelayHandler extends TextWebSocketHandler {

        private final boolean includeSender;
        private final boolean trackPresence;
        private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();

        RelayHandler(boolean includeSender, boolean trackPresence) {
            this.includeSender = includeSender;
            this.trackPresence = trackPresence;
        }

        private String param(WebSocketSession session, String key, String def) {
            String query = session.getUri() == null ? null : session.getUri().getRawQuery();
            if (query != null) {
                for (String part : query.split("&")) {
                    if (part.startsWith(key + "=")) {
                        return URLDecoder.decode(part.substring(key.length() + 1), StandardCharsets.UTF_8);
                    }
                }
            }
            return def;
        }

        private String roomOf(WebSocketSession session) {
            return param(session, "room", "general");
        }

        private void broadcastPresence(String room) {
            Set<WebSocketSession> members = rooms.getOrDefault(room, Set.of());
            Set<String> names = new LinkedHashSet<>();
            for (WebSocketSession s : members) {
                if (s.isOpen()) names.add(param(s, "user", "?"));
            }
            StringBuilder sb = new StringBuilder("{\"type\":\"presence\",\"users\":[");
            boolean first = true;
            for (String n : names) {
                if (!first) sb.append(",");
                first = false;
                String clean = n.replaceAll("\\p{Cntrl}", "").replace("\\", "\\\\").replace("\"", "\\\"");
                sb.append("\"").append(clean).append("\"");
            }
            sb.append("]}");
            TextMessage msg = new TextMessage(sb.toString());
            for (WebSocketSession s : members) {
                if (s.isOpen()) {
                    synchronized (s) {
                        try {
                            s.sendMessage(msg);
                        } catch (Exception e) {
                            // mtumiaji ameondoka, hakuna tatizo
                        }
                    }
                }
            }
        }

        @Override
        public void afterConnectionEstablished(WebSocketSession session) {
            String room = roomOf(session);
            rooms.computeIfAbsent(room, k -> new CopyOnWriteArraySet<>()).add(session);
            if (trackPresence) broadcastPresence(room);
        }

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
            Set<WebSocketSession> members = rooms.getOrDefault(roomOf(session), Set.of());
            for (WebSocketSession s : members) {
                if (!s.isOpen()) continue;
                if (!includeSender && s.getId().equals(session.getId())) continue;
                synchronized (s) {
                    s.sendMessage(message);
                }
            }
        }

        @Override
        public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
            String room = roomOf(session);
            Set<WebSocketSession> members = rooms.get(room);
            if (members != null) members.remove(session);
            if (trackPresence) broadcastPresence(room);
        }
    }
}