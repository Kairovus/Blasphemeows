package com.blasphemeows.backend.service;

import com.blasphemeows.backend.model.GameSave;
import com.blasphemeows.backend.model.User;
import com.blasphemeows.backend.repository.GameSaveRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GameSaveService {
    private static final int MAX_SAVE_LENGTH = 65536;

    private final GameSaveRepository gameSaveRepository;
    private final ObjectMapper objectMapper;

    public GameSaveService(GameSaveRepository gameSaveRepository, ObjectMapper objectMapper) {
        this.gameSaveRepository = gameSaveRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Optional<JsonNode> load(User user) {
        return gameSaveRepository.findByUserId(user.getId()).map(this::readSaveData);
    }

    @Transactional
    public JsonNode save(User user, JsonNode saveData) {
        if (saveData == null || !saveData.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Save data must be a JSON object");
        }

        String serialized = saveData.toString();
        if (serialized.length() > MAX_SAVE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Save data is too large");
        }

        GameSave gameSave = gameSaveRepository.findByUserId(user.getId()).orElseGet(GameSave::new);
        gameSave.setUser(user);
        gameSave.setSaveData(serialized);
        gameSaveRepository.save(gameSave);
        return saveData;
    }

    @Transactional
    public void delete(User user) {
        gameSaveRepository.deleteByUserId(user.getId());
    }

    private JsonNode readSaveData(GameSave gameSave) {
        try {
            return objectMapper.readTree(gameSave.getSaveData());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Stored save data is invalid", e);
        }
    }
}
