package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.RoundStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** Une manche servie : sa question figée, son état, ses instants et les réponses des joueurs. */
@Getter
@Setter
@Entity
@Table(name = "round_entry")
public class GameRoundJpaEntity {

    @Id
    @Column(name = "id")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private GameJpaEntity game;

    @Enumerated(EnumType.STRING)
    @Column(name = "round", nullable = false)
    private RoundIdentifier round;

    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "correct_answer", nullable = false)
    private Choice correctAnswer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "translations", nullable = false)
    private String translationsJson;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "difficulty")
    private String difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RoundStatus status;

    @Column(name = "shown_at")
    private Instant shownAt;

    @Column(name = "reveal_at")
    private Instant revealAt;

    @Column(name = "revealed_at")
    private Instant revealedAt;

    @Column(name = "answer_deadline_at")
    private Instant answerDeadlineAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "next_round_at")
    private Instant nextRoundAt;

    @OneToMany(mappedBy = "round", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("participantId")
    private Set<RoundAnswerJpaEntity> answers = new LinkedHashSet<>();
}
