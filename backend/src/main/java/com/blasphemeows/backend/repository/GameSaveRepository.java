package com.blasphemeows.backend.repository;

import com.blasphemeows.backend.model.GameSave;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameSaveRepository extends JpaRepository<GameSave, Long> {
    Optional<GameSave> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
