package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.model.GameStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Entité JPA pour la projection read-only de l'état global d'une partie.
 */
@Setter
@Getter
@Entity
@Table(name = "game_entry")
public class GameEntity {

    @Id
    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "player1_id", nullable = false)
    private String player1Id;

    @Column(name = "player1_name", nullable = false)
    private String player1Name;

    @Column(name = "player2_id")
    private String player2Id;

    @Column(name = "player2_name")
    private String player2Name;

    @Enumerated(EnumType.STRING)
    @Column(name = "player2Type", nullable = false, length = 10)
    private GamePlayerType opponent;

    @Enumerated(EnumType.STRING)
    @Column(name = "bot_difficulty", length = 10)
    private BotDifficulty botDifficulty;

    @Column(name = "player1_rating")
    private Integer player1Rating;

    @Column(name = "player2_rating")
    private Integer player2Rating;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private GameStatus status;

    @Column(name = "player1_score")
    private int player1Score;

    @Column(name = "player2_score")
    private int player2Score;

    @Column(name = "winner_id")
    private String winnerId;

    @Column(name = "forfeiter_id")
    private String forfeiterId;

    @Column(name = "cancel_reason", length = 32)
    private String cancelReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "first_round_at")
    private Instant firstRoundAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("round ASC")
    private List<GameRoundEntity> rounds = new ArrayList<>();

}
