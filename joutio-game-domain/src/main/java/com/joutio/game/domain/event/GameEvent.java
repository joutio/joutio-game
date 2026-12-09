package com.joutio.game.domain.event;

import com.joutio.game.domain.identifier.*;
import com.joutio.game.domain.model.*;
import org.jmolecules.event.types.DomainEvent;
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
public sealed interface GameEvent extends DomainEvent {
    GameIdentifier gameId();

    record GameCreatedEvent(
            GameIdentifier gameId,
            TopicIdentifier topicId,
            PlayerIdentifier player1Id,
            String player1Name,
            PlayerIdentifier player2Id,
            @Nullable String player2Name,
            PlayerType player2Type,
            List<QuestionSnapshot> questions,
            @Nullable BotDifficulty botDifficulty,
            @Nullable PlayerProgressSnapshot player1Progress,
            @Nullable PlayerProgressSnapshot player2Progress,
            Instant createdAt
    ) implements GameEvent {
    }

    record GameStartedEvent(
            GameIdentifier gameId,
            Instant startedAt,
            Instant firstRoundAt
    ) implements GameEvent {
    }

    record GameCancelledEvent(
            GameIdentifier gameId,
            CancelReason reason,
            Instant cancelledAt
    ) implements GameEvent {
    }

    /**
     * Un joueur a abandonné une partie en cours. L'adversaire est vainqueur ; l'état terminal
     * est porté par le {@link GameEndedEvent} qui suit.
     */
    record GameForfeitedEvent(
            GameIdentifier gameId,
            PlayerIdentifier forfeiterId,
            Instant forfeitedAt
    ) implements GameEvent {
    }

    /**
     * La question est affichée. {@code revealAt} est l'instant absolu où les réponses
     * seront révélées et le chrono armé.
     */
    record RoundStartedEvent(
            GameIdentifier gameId,
            RoundIdentifier round,
            Instant shownAt,
            Instant revealAt
    ) implements GameEvent {
    }

    /**
     * Les réponses sont révélées et le chrono démarre ; il expire à {@code answerDeadlineAt}.
     * C'est le « timer started » du round, et le seul moment où répondre devient possible.
     */
    record QuestionRevealedEvent(
            GameIdentifier gameId,
            RoundIdentifier round,
            Instant revealedAt,
            Instant answerDeadlineAt
    ) implements GameEvent {
    }

    record QuestionAnsweredEvent(
            GameIdentifier gameId,
            RoundIdentifier round,
            QuestionIdentifier questionId,
            PlayerIdentifier playerId,
            PlayerType playerType,
            Choice choice,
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
            GameIdentifier gameId,
            RoundIdentifier closedRound,
            @Nullable RoundIdentifier nextRound,
            Choice correctAnswer,
            Instant closedAt,
            @Nullable Instant nextRoundAt
    ) implements GameEvent {
    }

    record GameEndedEvent(
            GameIdentifier gameId,
            @Nullable PlayerIdentifier winnerId,
            PlayerIdentifier player1Id,
            String player1Name,
            PlayerIdentifier player2Id,
            @Nullable String player2Name,
            TopicIdentifier topicId,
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
