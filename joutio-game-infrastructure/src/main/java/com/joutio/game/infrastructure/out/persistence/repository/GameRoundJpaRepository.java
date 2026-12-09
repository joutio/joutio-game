package com.joutio.game.infrastructure.out.persistence.repository;

import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.infrastructure.out.persistence.entity.GameRoundJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface GameRoundJpaRepository extends JpaRepository<GameRoundJpaEntity, String> {

    List<GameRoundJpaEntity> findDistinctByGameTopicIdAndStatusNotAndGameParticipantsPlayerIdIn(
            String topicId, RoundStatus status, Collection<String> playerIds);
}
