package com.joutio.game.application.aggregate;

import com.joutio.game.application.entity.ParticipantEntity;
import com.joutio.game.application.entity.QuestionEntity;
import com.joutio.game.application.entity.RoundEntity;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.exception.GameProblems;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.model.Rules;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Une partie à deux joueurs (humain ou bot) : sept manches, réponses, score, abandon, fin, annulation.
 *
 * <p>Chaque handler commence par ses invariants ({@code requireXxx}) puis applique ses faits. Les manches jugent les
 * réponses ({@link RoundEntity#answer}), les participants tiennent leur score et leur bilan. Les questions sont
 * préparées par l'appelant ({@code CreateGameCommand}) ; le déroulé est cadencé par {@code GameFlowSaga}.</p>
 *
 * <p>Une partie dépasse cent événements : le cache Axon ({@code gameAggregateCache}) évite de la rejouer à chaque
 * commande.</p>
 */
@Aggregate(cache = "gameAggregateCache")
public class GameAggregate implements AggregateRoot<GameAggregate, GameIdentifier> {

    @AggregateIdentifier
    private GameIdentifier gameId;
    private TopicIdentifier topicId;
    private GameStatus status;
    private RoundIdentifier currentRound;
    private final List<ParticipantEntity> participants = new ArrayList<>();
    private final List<RoundEntity> rounds = new ArrayList<>();

    protected GameAggregate() {
    }

    @Override
    public GameIdentifier getId() {
        return gameId;
    }

    // ── Cycle de vie ──

    /**
     * Crée la partie et la démarre : la salle a garanti la présence des deux joueurs.
     */
    @CommandHandler
    public GameAggregate(GameCommand.CreateGameCommand command) {
        Instant createdAt = GenericEventMessage.clock.instant();
        Instant firstRoundAt = createdAt.plusMillis(Rules.MATCH_INTRO_MS);

        apply(
                new GameEvent.GameCreatedEvent(
                        command.gameId(),
                        command.topicId(),
                        command.player1Id(),
                        command.player1Name(),
                        command.player2Id(),
                        command.player2Name(),
                        command.player2Type(),
                        command.questions(),
                        command.botDifficulty(),
                        command.player1Progress(),
                        command.player2Progress(),
                        createdAt
                )
        );
        apply(
                new GameEvent.GameStartedEvent(
                        command.gameId(),
                        createdAt,
                        firstRoundAt
                )
        );
    }

    /**
     * Un joueur abandonne : son adversaire gagne.
     */
    @CommandHandler
    public void handle(GameCommand.ForfeitGameCommand command) {
        requireInProgress();
        ParticipantEntity forfeiter = requireParticipant(command.playerId());

        ParticipantEntity winner = participant(forfeiter.getId().opponent());
        Instant forfeitedAt = GenericEventMessage.clock.instant();

        apply(new GameEvent.GameForfeitedEvent(gameId, forfeiter.getPlayerId(), forfeitedAt));
        apply(ended(winner.getPlayerId(), forfeitedAt));
    }

    /**
     * Clôt la partie au score : après la dernière manche, ou à l'expiration.
     */
    @CommandHandler
    public void handle(GameCommand.EndGameCommand command) {
        requireInProgress();

        apply(ended(winnerByScore(), GenericEventMessage.clock.instant()));
    }

    /**
     * Annule la partie sans vainqueur ; sans effet sur une partie déjà terminée ou annulée.
     */
    @CommandHandler
    public void handle(GameCommand.CancelGameCommand command) {
        if (isOver()) {
            return;
        }

        apply(new GameEvent.GameCancelledEvent(gameId, command.reason(), GenericEventMessage.clock.instant()));
    }

    // ── Manches ──

    /**
     * Affiche la question de la manche courante ; les réponses seront révélées à {@code revealAt}.
     */
    @CommandHandler
    public void handle(GameCommand.StartRoundCommand command) {
        requireInProgress();
        RoundEntity round = round(currentRound);
        requireStartable(round);

        Instant shownAt = GenericEventMessage.clock.instant();
        Instant revealAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);

        apply(new GameEvent.RoundStartedEvent(gameId, currentRound, shownAt, revealAt));
    }

    /**
     * Révèle les réponses et arme le chrono.
     */
    @CommandHandler
    public void handle(GameCommand.RevealQuestionCommand command) {
        requireInProgress();
        RoundEntity round = round(currentRound);
        requireRevealable(round);

        Instant revealedAt = GenericEventMessage.clock.instant();
        Instant answerDeadlineAt = revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS);

        apply(new GameEvent.QuestionRevealedEvent(gameId, currentRound, revealedAt, answerDeadlineAt));
    }

    /**
     * Réponse d'un joueur à la manche courante, au temps retenu ({@link Rules#retainedAnswerMs}). Un renvoi d'une
     * réponse déjà enregistrée (requête perdue puis rejouée par le client) est sans effet.
     */
    @CommandHandler
    public void handle(GameCommand.AnswerQuestionCommand command) {
        requireInProgress();
        ParticipantEntity participant = requireParticipant(command.playerId());
        RoundEntity round = requireCurrentRound(command.round());
        if (round.hasAnswered(participant.getId())) {
            return;
        }
        requireAnswerable(round);
        long retainedMs = requireInTime(round, GenericEventMessage.clock.instant(), command.clientElapsedMs());

        Instant answeredAt = round.getRevealedAt().plusMillis(retainedMs);

        apply(round.answer(gameId, participant, command.choice(), answeredAt));
    }

    /**
     * Échéance de la manche : chaque participant qui n'a pas répondu reçoit une réponse vide à l'échéance, comptée
     * fausse.
     */
    @CommandHandler
    public void handle(GameCommand.ExpireRoundCommand command) {
        requireInProgress();
        RoundEntity round = requireCurrentRound(command.round());
        requireAnswerable(round);

        for (ParticipantEntity participant : participants) {
            if (round.hasAnswered(participant.getId())) {
                continue;
            }
            apply(round.answer(gameId, participant, null, round.getAnswerDeadlineAt()));
        }
    }

    /**
     * Clôt la manche courante.
     */
    @CommandHandler
    public void handle(GameCommand.CloseRoundCommand command) {
        requireInProgress();
        RoundEntity round = round(currentRound);
        requireAnswerable(round);

        RoundIdentifier nextRound = currentRound.next();
        Instant closedAt = GenericEventMessage.clock.instant();
        Instant nextRoundAt = null;
        if (nextRound != null) {
            nextRoundAt = closedAt.plusMillis(Rules.ROUND_TRANSITION_MS);
        }

        apply(new GameEvent.RoundClosedEvent(
                gameId,
                currentRound,
                nextRound,
                round.getQuestion().getCorrectAnswer(),
                closedAt,
                nextRoundAt
        ));
    }

    // ── État ──

    @EventSourcingHandler
    void on(GameEvent.GameCreatedEvent event) {
        gameId = event.gameId();
        topicId = event.topicId();
        status = GameStatus.IN_PROGRESS;
        currentRound = RoundIdentifier.ROUND_1;
        participants.add(new ParticipantEntity(
                ParticipantIdentifier.PLAYER_1,
                event.player1Id(),
                event.player1Name(),
                PlayerType.HUMAN));
        participants.add(new ParticipantEntity(
                ParticipantIdentifier.PLAYER_2,
                event.player2Id(),
                event.player2Name(),
                event.player2Type()));
        for (RoundIdentifier round : RoundIdentifier.values()) {
            rounds.add(new RoundEntity(round, new QuestionEntity(event.questions().of(round))));
        }
    }

    @EventSourcingHandler
    void on(GameEvent.GameStartedEvent event) {
        status = GameStatus.IN_PROGRESS;
    }

    @EventSourcingHandler
    void on(GameEvent.RoundStartedEvent event) {
        round(event.round()).show();
    }

    @EventSourcingHandler
    void on(GameEvent.QuestionRevealedEvent event) {
        round(event.round()).reveal(event.revealedAt(), event.answerDeadlineAt());
    }

    @EventSourcingHandler
    void on(GameEvent.QuestionAnsweredEvent event) {
        RoundEntity round = round(event.round());
        ParticipantEntity participant = requireParticipant(event.playerId());
        round.answeredBy(participant.getId());
        participant.record(event.pointsEarned(), event.correct(), event.timeMs(), round.getQuestion().isIllustrated());
    }

    @EventSourcingHandler
    void on(GameEvent.RoundClosedEvent event) {
        round(event.closedRound()).close();
        currentRound = event.nextRound();
    }

    @EventSourcingHandler
    void on(GameEvent.GameEndedEvent event) {
        status = GameStatus.FINISHED;
    }

    @EventSourcingHandler
    void on(GameEvent.GameCancelledEvent event) {
        status = GameStatus.CANCELED;
    }

    // ── Invariants ──

    private void requireInProgress() {
        if (status != GameStatus.IN_PROGRESS) {
            throw new GameProblems.GameNotInProgressProblem(gameId, String.valueOf(status));
        }
    }

    private ParticipantEntity requireParticipant(PlayerIdentifier playerId) {
        for (ParticipantEntity participant : participants) {
            if (participant.is(playerId)) {
                return participant;
            }
        }
        throw new GameProblems.ParticipantNotInGameProblem(gameId, playerId);
    }

    private RoundEntity requireCurrentRound(RoundIdentifier round) {
        if (round != currentRound) {
            throw new GameProblems.RoundMismatchProblem(gameId, String.valueOf(round), String.valueOf(currentRound));
        }
        return round(round);
    }

    private void requireStartable(RoundEntity round) {
        if (!round.is(RoundStatus.CREATED)) {
            throw new GameProblems.RoundNotStartableProblem(gameId, round.getId().name(), round.getStatus().name());
        }
    }

    private void requireRevealable(RoundEntity round) {
        if (!round.is(RoundStatus.QUESTION_SHOWN)) {
            throw new GameProblems.RoundNotRevealableProblem(gameId, round.getId().name(), round.getStatus().name());
        }
    }

    private void requireAnswerable(RoundEntity round) {
        if (!round.is(RoundStatus.ANSWERABLE)) {
            throw new GameProblems.RoundNotRevealedProblem(gameId, round.getId().name(), round.getStatus().name());
        }
    }

    /**
     * Le temps retenu de la réponse, si elle tient dans le chrono et sa grâce.
     */
    private long requireInTime(RoundEntity round, Instant receivedAt, @Nullable Long clientElapsedMs) {
        long serverElapsedMs = Duration.between(round.getRevealedAt(), receivedAt).toMillis();
        long retainedMs = Rules.retainedAnswerMs(clientElapsedMs, serverElapsedMs);
        if (receivedAt.isAfter(round.getAnswerDeadlineAt().plusMillis(Rules.ANSWER_GRACE_MS))
                || retainedMs > Rules.ANSWER_WINDOW_MS) {
            throw new GameProblems.AnswerAfterDeadlineProblem(gameId, round.getId().name(), retainedMs);
        }
        return retainedMs;
    }

    // ── Lectures de l'état ──

    private ParticipantEntity participant(ParticipantIdentifier participantId) {
        for (ParticipantEntity participant : participants) {
            if (participant.getId() == participantId) {
                return participant;
            }
        }
        throw new IllegalStateException("No participant " + participantId + " in game " + gameId);
    }

    private RoundEntity round(RoundIdentifier roundId) {
        return rounds.get(roundId.ordinal());
    }

    private boolean isOver() {
        return status == GameStatus.FINISHED || status == GameStatus.CANCELED;
    }

    private @Nullable PlayerIdentifier winnerByScore() {
        ParticipantEntity first = participant(ParticipantIdentifier.PLAYER_1);
        ParticipantEntity second = participant(ParticipantIdentifier.PLAYER_2);
        if (first.getScore() == second.getScore()) {
            return null;
        }
        if (first.getScore() > second.getScore()) {
            return first.getPlayerId();
        }
        return second.getPlayerId();
    }

    private GameEvent.GameEndedEvent ended(@Nullable PlayerIdentifier winnerId, Instant endedAt) {
        ParticipantEntity first = participant(ParticipantIdentifier.PLAYER_1);
        ParticipantEntity second = participant(ParticipantIdentifier.PLAYER_2);
        return new GameEvent.GameEndedEvent(
                gameId,
                winnerId,
                first.getPlayerId(),
                first.getPlayerName(),
                second.getPlayerId(),
                second.getPlayerName(),
                topicId,
                first.getScore(),
                second.getScore(),
                first.getCorrectAnswers(),
                second.getCorrectAnswers(),
                first.getFastAnswers(),
                second.getFastAnswers(),
                first.getIllustratedCorrectAnswers(),
                second.getIllustratedCorrectAnswers(),
                endedAt
        );
    }
}
