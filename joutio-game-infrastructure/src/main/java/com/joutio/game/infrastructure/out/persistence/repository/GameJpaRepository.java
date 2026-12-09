package com.joutio.game.infrastructure.out.persistence.repository;

import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.infrastructure.out.persistence.entity.GameJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface GameJpaRepository extends JpaRepository<GameJpaEntity, String> {

    List<GameJpaEntity> findByStatusAndLastScheduledAtBefore(GameStatus status, Instant before);
}
