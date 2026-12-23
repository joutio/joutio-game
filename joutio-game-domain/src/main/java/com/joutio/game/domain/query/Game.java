package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.RoundStatus;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Une partie, servie aux joueurs ({@code GetGameQuery}) et poussée entière à chaque changement :
 * la projection y applique les {@link GameEvent} ({@link #apply}). Modèle de lecture : il ne protège aucune règle, c'est
 * {@code GameAggregate} qui décide.
 *
 * @param version      séquence du dernier événement appliqué
 * @param participants les deux joueurs, par place
 * @param firstRoundAt début prévu de la première manche (intro du duel)
 * @param forfeiterId  joueur qui a abandonné, {@code null} sans abandon
 */
@QueryModel
@Builder(toBuilder = true)
public record Game(
        GameIdentifier gameId,
        long version,
        TopicIdentifier topicId,
        List<GameParticipant> participants,
        @Nullable BotDifficulty botDifficulty,
        GameStatus status,
        @Nullable PlayerIdentifier winnerId,
        @Nullable PlayerIdentifier forfeiterId,
        @Nullable CancelReason cancelReason,
        Instant createdAt,
        @Nullable Instant startedAt,
        @Nullable Instant firstRoundAt,
        @Nullable Instant endedAt,
        List<GameRound> rounds
) {

    /** La partie à sa création : une manche par question, aucune encore affichée. */
    public static Game created(GameEvent.GameCreatedEvent event, long version) {
        GameParticipant first = new GameParticipant(
                ParticipantIdentifier.PLAYER_1,
                event.player1Id(),
                event.player1Name(),
                PlayerType.HUMAN,
                event.player1Progress(),
                0
        );
        GameParticipant second = new GameParticipant(
                ParticipantIdentifier.PLAYER_2,
                event.player2Id(),
                event.player2Name(),
                event.player2Type(),
                event.player2Progress(),
                0
        );

        List<GameRound> rounds = new ArrayList<>();
        for (RoundIdentifier round : RoundIdentifier.values()) {
            rounds.add(round(round, event.questions().of(round)));
        }

        return Game.builder()
                .gameId(event.gameId())
                .version(version)
                .topicId(event.topicId())
                .participants(List.of(first, second))
                .botDifficulty(event.botDifficulty())
                .status(GameStatus.IN_PROGRESS)
                .createdAt(event.createdAt())
                .rounds(List.copyOf(rounds))
                .build();
    }

    /** La partie après {@code event}, de séquence {@code version}. */
    public Game apply(GameEvent event, long version) {
        Game next = switch (event) {
            case GameEvent.GameCreatedEvent created -> created(created, version);
            case GameEvent.GameStartedEvent started -> toBuilder()
                    .status(GameStatus.IN_PROGRESS)
                    .startedAt(started.startedAt())
                    .firstRoundAt(started.firstRoundAt())
                    .build();
            case GameEvent.RoundStartedEvent started -> withRound(started.round(), round -> round.toBuilder()
                    .status(RoundStatus.QUESTION_SHOWN)
                    .shownAt(started.shownAt())
                    .revealAt(started.revealAt())
                    .build());
            case GameEvent.QuestionRevealedEvent revealed -> withRound(revealed.round(), round -> round.toBuilder()
                    .status(RoundStatus.ANSWERABLE)
                    .revealedAt(revealed.revealedAt())
                    .answerDeadlineAt(revealed.answerDeadlineAt())
                    .build());
            case GameEvent.QuestionAnsweredEvent answered -> answered(answered);
            case GameEvent.RoundClosedEvent closed -> withRound(closed.closedRound(), round -> round.toBuilder()
                    .status(RoundStatus.CLOSED)
                    .closedAt(closed.closedAt())
                    .nextRoundAt(closed.nextRoundAt())
                    .build());
            case GameEvent.GameForfeitedEvent forfeited -> toBuilder()
                    .forfeiterId(forfeited.forfeiterId())
                    .build();
            case GameEvent.GameEndedEvent ended -> toBuilder()
                    .status(GameStatus.FINISHED)
                    .winnerId(ended.winnerId())
                    .endedAt(ended.endedAt())
                    .build();
            case GameEvent.GameCancelledEvent cancelled -> toBuilder()
                    .status(GameStatus.CANCELED)
                    .cancelReason(cancelled.reason())
                    .build();
        };
        return next.toBuilder().version(version).build();
    }

    /** L'issue de la partie pour {@code playerId}. */
    public GameOutcome outcomeFor(PlayerIdentifier playerId) {
        if (status == GameStatus.IN_PROGRESS) {
            return GameOutcome.IN_PROGRESS;
        }
        if (status == GameStatus.CANCELED) {
            return GameOutcome.CANCELLED;
        }
        if (winnerId == null) {
            return GameOutcome.DRAW;
        }
        if (winnerId.equals(playerId)) {
            return GameOutcome.WIN;
        }
        return GameOutcome.LOSS;
    }

    /** Vrai si {@code playerId} joue la partie. */
    public boolean involves(PlayerIdentifier playerId) {
        return participants.stream().anyMatch(participant -> participant.playerId().equals(playerId));
    }

    /** Le joueur {@code participantId}. */
    public GameParticipant participant(ParticipantIdentifier participantId) {
        return participants.stream()
                .filter(participant -> participant.participantId() == participantId)
                .findFirst()
                .orElseThrow();
    }

    private Game answered(GameEvent.QuestionAnsweredEvent event) {
        GameParticipant player = participants.stream()
                .filter(participant -> participant.playerId().equals(event.playerId()))
                .findFirst()
                .orElseThrow();
        RoundAnswer answer = new RoundAnswer(player.participantId(), event.choice(), event.pointsEarned(), event.timeMs());

        Game next = withRound(event.round(), round -> {
            List<RoundAnswer> answers = new ArrayList<>(round.answers());
            answers.add(answer);
            return round.toBuilder().answers(List.copyOf(answers)).build();
        });

        List<GameParticipant> scored = participants.stream()
                .map(participant -> participant.participantId() == player.participantId()
                        ? participant.withScore(participant.score() + event.pointsEarned())
                        : participant)
                .toList();
        return next.toBuilder().participants(scored).build();
    }

    private Game withRound(RoundIdentifier target, UnaryOperator<GameRound> change) {
        List<GameRound> changed = rounds.stream()
                .map(round -> round.round() == target ? change.apply(round) : round)
                .toList();
        return toBuilder().rounds(changed).build();
    }

    private static GameRound round(RoundIdentifier round, QuestionSnapshot question) {
        return GameRound.builder()
                .round(round)
                .questionId(question.questionId())
                .correctAnswer(question.correctAnswer())
                .translations(question.translations())
                .imageUrl(question.imageUrl())
                .difficulty(question.difficulty())
                .status(RoundStatus.CREATED)
                .answers(List.of())
                .build();
    }
}
