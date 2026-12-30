package com.teamchat.teamchat;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageRepository messageRepository;

    public MessageController(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @GetMapping
    public List<Message> history(@RequestParam(defaultValue = "general") String room) {
        List<Message> list = new ArrayList<>(messageRepository.findTop50ByRoomOrderByIdDesc(room));
        Collections.reverse(list);
        return list;
    }

    @PostMapping
    public ResponseEntity<Void> save(@RequestBody Message incoming) {
        if (incoming.getSender() == null || incoming.getSender().isBlank()
                || incoming.getContent() == null || incoming.getContent().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        Message m = new Message();
        m.setSender(incoming.getSender());
        m.setContent(incoming.getContent());
        String room = incoming.getRoom();
        m.setRoom(room == null || room.isBlank() ? "general" : room);
        messageRepository.save(m);
        return ResponseEntity.ok().build();
    }
    @MessageMapping("/meeting/{roomId}/chat")
    @SendTo("/topic/meeting/{roomId}")
    public Map<String, Object> sendMeetingMessage(
            @DestinationVariable String roomId,
            @Payload Map<String, Object> payload) {

        Map<String, Object> msg = new HashMap<>();
        msg.put("sender", String.valueOf(payload.getOrDefault("sender", "Guest")));
        msg.put("text", String.valueOf(payload.getOrDefault("text", "")).trim());
        msg.put("roomId", roomId);
        msg.put("timestamp", java.time.LocalTime.now().toString().substring(0, 5));
        return msg;
    }
}