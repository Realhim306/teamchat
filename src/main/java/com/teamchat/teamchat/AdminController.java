package com.teamchat.teamchat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final Set<String> tokens = ConcurrentHashMap.newKeySet();

    @Value("${admin.username:}")
    private String adminUsername;

    @Value("${admin.password:}")
    private String adminPassword;

    public AdminController(UserRepository userRepository, MessageRepository messageRepository) {
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
    }

    private boolean same(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private boolean authorized(String token) {
        return token != null && tokens.contains(token);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Map<String, String> body) {
        if (adminUsername.isBlank() || adminPassword.isBlank()
                || !same(adminUsername, body.get("username"))
                || !same(adminPassword, body.get("password"))) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Jina au nenosiri la admin si sahihi"));
        }
        String token = UUID.randomUUID().toString();
        tokens.add(token);
        return ResponseEntity.ok(Map.of("token", token));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> stats(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authorized(token)) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(Map.of(
                "users", userRepository.count(),
                "messages", messageRepository.count()));
    }

    @GetMapping("/users")
    public ResponseEntity<?> users(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authorized(token)) return ResponseEntity.status(401).build();
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : userRepository.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            list.add(m);
        }
        return ResponseEntity.ok(list);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id,
            @RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authorized(token)) return ResponseEntity.status(401).build();
        userRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/rooms")
    public ResponseEntity<?> rooms(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authorized(token)) return ResponseEntity.status(401).build();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object[] row : messageRepository.countByRoom()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("room", row[0]);
            m.put("count", row[1]);
            list.add(m);
        }
        return ResponseEntity.ok(list);
    }

    @DeleteMapping("/rooms/{room}/messages")
    public ResponseEntity<Void> clearRoom(@PathVariable String room,
            @RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authorized(token)) return ResponseEntity.status(401).build();
        messageRepository.deleteByRoom(room);
        return ResponseEntity.ok().build();
    }
}