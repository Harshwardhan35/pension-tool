package com.pension.pension_Tool.controller;
import com.pension.pension_Tool.dto.ChatRequest;
import com.pension.pension_Tool.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//Marks this class as a REST controller
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    //Constructor injection
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    //Endpoint to send user message to AI and return AI's reply
    @PostMapping("/ask")
    public ResponseEntity<String> ask(@RequestBody ChatRequest request) {
        String reply = chatService.ask(request.getMessage());
        return ResponseEntity.ok(reply);
    }

    // (Optional) Simple health check/test endpoint
    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("ChatController is up!");
    }
}
