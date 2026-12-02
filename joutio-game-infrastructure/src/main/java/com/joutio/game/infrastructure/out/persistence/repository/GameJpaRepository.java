package com.joutio.game.infrastructure.out.persistence.repository;

import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.infrastructure.out.persistence.entity.GameEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public interface GameJpaRepository extends JpaRepository<GameEntity, String>, JpaSpecificationExecutor<GameEntity> {

    @Query("""
            select g from GameEntity g
            where g.status = :status
              and g.opponent = :opponent
              and (g.player1Id = :playerId or g.player2Id = :playerId)
            order by g.createdAt desc
            """)
    List<GameEntity> findActiveGamesByPlayerId(@Param("playerId") String playerId,
                                               @Param("status") GameStatus status,
                                               @Param("opponent") GamePlayerType opponent);

    @Query("""
            select g from GameEntity g
            where (g.player1Id = :playerId or g.player2Id = :playerId)
              and g.status = :status
            order by g.createdAt desc
            """)
    List<GameEntity> findInProgressGamesByPlayerId(@Param("playerId") String playerId,
                                                   @Param("status") GameStatus status);

    /**
     * Questions distinctes effectivement répondues par un joueur sur un thème (timeouts exclus) :
     * la clé {@code question_id} est dédupliquée entre les manches et les parties.
     */
    /** Duels terminés entre deux joueurs : total, victoires de {@code playerId}, défaites, nuls. */
    @Query("""
            select count(g),
                   coalesce(sum(case when g.winnerId = :playerId then 1 else 0 end), 0),
                   coalesce(sum(case when g.winnerId = :againstId then 1 else 0 end), 0),
                   coalesce(sum(case when g.winnerId is null then 1 else 0 end), 0)
            from GameEntity g
            where g.status = com.joutio.game.domain.model.GameStatus.FINISHED
              and ((g.player1Id = :playerId and g.player2Id = :againstId)
                or (g.player1Id = :againstId and g.player2Id = :playerId))
            """)
    List<Object[]> countHeadToHead(@Param("playerId") String playerId, @Param("againstId") String againstId);

    @Query("""
            select count(distinct r.questionId)
            from GameEntity g join g.rounds r
            where g.topicId = :topicId
              and (
                (g.player1Id = :playerId and r.player1Choice is not null)
                or (g.player2Id = :playerId and r.player2Choice is not null)
              )
            """)
    long countAnsweredQuestions(@Param("playerId") String playerId, @Param("topicId") String topicId);

    /**
     * Questions distinctes déjà jouées par les joueurs sur un thème : rounds réellement affichés
     * ({@code status != CREATED}) des parties où le joueur a participé (peu importe le côté).
     */
    @Query("""
            select distinct r.questionId
            from GameEntity g join g.rounds r
            where g.topicId = :topicId
              and r.status <> com.joutio.game.domain.model.GameRoundStatus.CREATED
              and (g.player1Id in :playerIds or g.player2Id in :playerIds)
            """)
    List<String> findPlayedQuestionIds(@Param("topicId") String topicId,
                                       @Param("playerIds") Collection<String> playerIds);

    @Query("""
            select g.gameId from GameEntity g
            where g.status = com.joutio.game.domain.model.GameStatus.IN_PROGRESS
              and g.createdAt < :before
              and (g.startedAt is null or g.startedAt < :before)
              and not exists (
                select r from GameRoundEntity r
                where r.game = g and r.answerDeadlineAt >= :before
              )
            """)
    List<String> findStalledInProgressIds(@Param("before") Instant before);
}
