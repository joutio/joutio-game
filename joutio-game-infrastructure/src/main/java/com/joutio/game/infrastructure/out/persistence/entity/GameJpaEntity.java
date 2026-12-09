package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.GameStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Une partie servie : une ligne par partie, ses joueurs et ses manches en lignes filles. */
@Getter
@Setter
@Entity
@Table(name = "game_entry")
public class GameJpaEntity {

    @Id
    @Column(name = "game_id")
    private String gameId;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Enumerated(EnumType.STRING)
    @Column(name = "bot_difficulty")
    private BotDifficulty botDifficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private GameStatus status;

    @Column(name = "winner_id")
    private String winnerId;

    @Column(name = "forfeiter_id")
    private String forfeiterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancel_reason")
    private CancelReason cancelReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "first_round_at")
    private Instant firstRoundAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    /** Dernier instant prévu d'une phase : au-delà, sans nouvel événement, la partie est bloquée. */
    @Column(name = "last_scheduled_at", nullable = false)
    private Instant lastScheduledAt;

    @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("participantId")
    private Set<GameParticipantJpaEntity> participants = new LinkedHashSet<>();

    @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("round")
    private List<GameRoundJpaEntity> rounds = new ArrayList<>();
}
