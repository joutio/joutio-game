package com.joutio.game.domain.event;

import com.joutio.game.domain.model.*;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * Événements du domaine Game.
 *
 * <p>Convention de temps : chaque événement de phase porte l'instant absolu de la phase
 * <b>suivante</b> ({@code firstRoundAt}, {@code revealAt}, {@code nextRoundAt}). Le client
 * n'anime qu'en direction de ces instants — il ne duplique aucune durée d'animation.
 */
public sealed interface GameEvent {
    String gameId();

    record GameCreatedEvent(
            String gameId,
            String topicId,
            String player1Id,
            String player1Name,
            @Nullable String player2Id,
            @Nullable String player2Name,
            GamePlayerType player2Type,
            List<GameQuestion> questions,
            @Nullable BotDifficulty botDifficulty,
            @Nullable PlayerProgressSnapshot player1Progress,
            @Nullable PlayerProgressSnapshot player2Progress,
            Instant createdAt
    ) implements GameEvent {
    }

    record GameStartedEvent(
            String gameId,
            Instant startedAt,
            Instant firstRoundAt
    ) implements GameEvent {
    }

    record GameCancelledEvent(
            String gameId,
            String reason,
            Instant cancelledAt
    ) implements GameEvent {
    }

    /**
     * Un joueur a abandonné une partie en cours. L'adversaire est vainqueur ; l'état terminal
     * est porté par le {@link GameEndedEvent} qui suit.
     */
    record GameForfeitedEvent(
            String gameId,
            String forfeiterId,
            Instant forfeitedAt
    ) implements GameEvent {
    }

    /**
     * La question est affichée. {@code revealAt} est l'instant absolu où les réponses
     * seront révélées et le chrono armé.
     */
    record RoundStartedEvent(
            String gameId,
            GameRoundType round,
            GameQuestion question,
            Instant shownAt,
            Instant revealAt
    ) implements GameEvent {
    }

    /**
     * Les réponses sont révélées et le chrono démarre ; il expire à {@code answerDeadlineAt}.
     * C'est le « timer started » du round, et le seul moment où répondre devient possible.
     */
    record QuestionRevealedEvent(
            String gameId,
            GameRoundType round,
            Instant revealedAt,
            Instant answerDeadlineAt,
            /* Réponse tirée pour le bot (partie contre un bot), {@code null} entre humains. */
            @Nullable BotAnswer botAnswer
    ) implements GameEvent {
    }

    record QuestionAnsweredEvent(
            String gameId,
            GameRoundType round,
            String questionId,
            String playerId,
            GamePlayerType playerType,
            GameQuestionChoice choice,
            boolean correct,
            Instant answeredAt,
            int pointsEarned,
            long timeMs
    ) implements GameEvent {
    }

    /**
     * Le round est clos ; {@code nextRoundAt} est l'instant absolu de début du round suivant
     * (null si c'était le dernier).
     */
    record RoundClosedEvent(
            String gameId,
            GameRoundType closedRound,
            @Nullable GameRoundType nextRound,
            GameQuestionChoice correctAnswer,
            Instant closedAt,
            @Nullable Instant nextRoundAt
    ) implements GameEvent {
    }

    record GameEndedEvent(
            String gameId,
            @Nullable String winnerId,
            String player1Id,
            String player1Name,
            @Nullable String player2Id,
            @Nullable String player2Name,
            String topicId,
            int player1FinalScore,
            int player2FinalScore,
            int player1CorrectAnswers,
            int player2CorrectAnswers,
            int player1FastAnswers,
            int player2FastAnswers,
            int player1ImageCorrectAnswers,
            int player2ImageCorrectAnswers,
            Instant endedAt
    ) implements GameEvent {
    }
}
