package com.joutio.game.infrastructure.out.persistence.repository;

import com.joutio.game.infrastructure.out.persistence.entity.RoundAnswerJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoundAnswerJpaRepository extends JpaRepository<RoundAnswerJpaEntity, String> {

    List<RoundAnswerJpaEntity> findByPlayerIdAndRoundGameTopicIdAndChoiceIsNotNull(String playerId, String topicId);
}
