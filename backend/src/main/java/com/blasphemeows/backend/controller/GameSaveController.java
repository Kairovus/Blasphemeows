package com.blasphemeows.backend.controller;

import com.blasphemeows.backend.model.User;
import com.blasphemeows.backend.service.GameSaveService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/game-save")
public class GameSaveController {

    private final GameSaveService gameSaveService;

    public GameSaveController(GameSaveService gameSaveService) {
        this.gameSaveService = gameSaveService;
    }

    @GetMapping
    public ResponseEntity<JsonNode> load(@AuthenticationPrincipal User user) {
        return gameSaveService.load(user)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public JsonNode save(
            @AuthenticationPrincipal User user,
            @RequestBody JsonNode saveData) {
        return gameSaveService.save(user, saveData);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user) {
        gameSaveService.delete(user);
        return ResponseEntity.noContent().build();
    }
}
