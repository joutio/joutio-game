package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.model.Choice;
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

/** La réponse d'un joueur à une manche ; {@code choice} vide pour une non-réponse. */
@Getter
@Setter
@Entity
@Table(name = "round_answer")
public class RoundAnswerJpaEntity {

    @Id
    @Column(name = "id")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "round_id", nullable = false)
    private GameRoundJpaEntity round;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_id", nullable = false)
    private ParticipantIdentifier participantId;

    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "choice")
    private Choice choice;

    @Column(name = "points", nullable = false)
    private int points;

    @Column(name = "time_ms", nullable = false)
    private long timeMs;
}
