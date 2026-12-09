package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Un joueur d'une partie, vu de son côté : son adversaire, son score et l'issue pour lui. C'est la table de son
 * historique ({@code @Searchable}).
 */
@Getter
@Setter
@Entity
@Table(name = "game_participant")
public class GameParticipantJpaEntity {

    @Id
    @Column(name = "id")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private GameJpaEntity game;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_id", nullable = false)
    private ParticipantIdentifier participantId;

    @Searchable(type = FieldType.STRING)
    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "player_name", nullable = false)
    private String playerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "player_type", nullable = false)
    private PlayerType playerType;

    @Column(name = "rating")
    private Integer rating;

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "score", nullable = false)
    private int score;

    @Searchable(type = FieldType.STRING)
    @Column(name = "opponent_id", nullable = false)
    private String opponentId;

    /** {@code PlayerType} de l'adversaire, en texte pour la recherche. */
    @Searchable(type = FieldType.STRING)
    @Column(name = "opponent_type", nullable = false)
    private String opponentType;

    @Searchable(type = FieldType.STRING)
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    /** {@code GameOutcome} pour ce joueur, en texte pour la recherche. */
    @Searchable(type = FieldType.STRING)
    @Column(name = "outcome", nullable = false)
    private String outcome;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private GameStatus status;

    @Searchable(type = FieldType.DATE)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
