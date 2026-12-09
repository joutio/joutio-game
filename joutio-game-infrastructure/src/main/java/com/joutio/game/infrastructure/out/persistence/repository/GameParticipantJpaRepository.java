package com.joutio.game.infrastructure.out.persistence.repository;

import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.infrastructure.out.persistence.entity.GameParticipantJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface GameParticipantJpaRepository extends JpaRepository<GameParticipantJpaEntity, String>,
        JpaSpecificationExecutor<GameParticipantJpaEntity> {

    List<GameParticipantJpaEntity> findByPlayerId(String playerId);

    List<GameParticipantJpaEntity> findByPlayerIdAndStatusOrderByCreatedAtDesc(String playerId, GameStatus status);

    Optional<GameParticipantJpaEntity> findFirstByPlayerIdAndStatusAndOpponentTypeOrderByCreatedAtDesc(
            String playerId, GameStatus status, String opponentType);

    int countByPlayerIdAndOpponentIdAndOutcome(String playerId, String opponentId, String outcome);
}
