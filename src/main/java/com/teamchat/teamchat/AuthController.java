package com.teamchat.teamchat;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody User user) {
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().length() < 4) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Jaza jina na nenosiri (angalau herufi 4)"));
        }
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Jina hilo limeshatumika"));
        }
        user.setPassword(encoder.encode(user.getPassword()));
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Umesajiliwa kikamilifu!"));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody User user) {
        Optional<User> found = userRepository.findByUsername(user.getUsername());
        if (found.isEmpty() || user.getPassword() == null
                || !encoder.matches(user.getPassword(), found.get().getPassword())) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Jina au nenosiri si sahihi"));
        }
        return ResponseEntity.ok(Map.of("message", "Karibu!", "username", found.get().getUsername()));
    }
}