package com.joutio.game.domain.aggregate;

import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.entity.ParticipantEntity;
import com.joutio.game.domain.entity.QuestionEntity;
import com.joutio.game.domain.entity.RoundEntity;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.exception.GameProblems;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Rules;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
    private final Map<ParticipantIdentifier, ParticipantEntity> participants = new EnumMap<>(ParticipantIdentifier.class);
    private final Map<RoundIdentifier, RoundEntity> rounds = new EnumMap<>(RoundIdentifier.class);

    protected GameAggregate() {
    }

    @Override
    public GameIdentifier getId() {
        return gameId;
    }

    // ── Cycle de vie ──

    /** Crée la partie et la démarre : la salle a garanti la présence des deux joueurs. */
    @CommandHandler
    public GameAggregate(GameCommand.CreateGameCommand command) {
        requireTopic(command.gameId(), command.topicId());
        requireParticipant(command.gameId(), ParticipantIdentifier.PLAYER_1, command.player1Id());
        requireParticipant(command.gameId(), ParticipantIdentifier.PLAYER_2, command.player2Id());
        requireQuestions(command.gameId(), command.topicId(), command.questions());

        Instant createdAt = Instant.now();
        Instant firstRoundAt = createdAt.plusMillis(Rules.MATCH_INTRO_MS);

        apply(new GameEvent.GameCreatedEvent(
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
        ));
        apply(new GameEvent.GameStartedEvent(command.gameId(), createdAt, firstRoundAt));
    }

    /** Un joueur abandonne : son adversaire gagne. */
    @CommandHandler
    public void handle(GameCommand.ForfeitGameCommand command) {
        requireInProgress();
        ParticipantEntity forfeiter = requireParticipant(command.playerId());

        ParticipantEntity winner = participants.get(forfeiter.getId().opponent());
        Instant forfeitedAt = Instant.now();

        apply(new GameEvent.GameForfeitedEvent(gameId, forfeiter.getPlayerId(), forfeitedAt));
        apply(ended(winner.getPlayerId(), forfeitedAt));
    }

    /** Clôt la partie au score : après la dernière manche, ou à l'expiration. */
    @CommandHandler
    public void handle(GameCommand.EndGameCommand command) {
        requireInProgress();

        apply(ended(winnerByScore(), Instant.now()));
    }

    /** Annule la partie sans vainqueur ; sans effet sur une partie déjà terminée ou annulée. */
    @CommandHandler
    public void handle(GameCommand.CancelGameCommand command) {
        if (isOver()) {
            return;
        }

        apply(new GameEvent.GameCancelledEvent(gameId, command.reason(), Instant.now()));
    }

    // ── Manches ──

    /** Affiche la question de la manche courante ; les réponses seront révélées à {@code revealAt}. */
    @CommandHandler
    public void handle(GameCommand.StartRoundCommand command) {
        requireInProgress();
        RoundEntity round = rounds.get(currentRound);
        requireStartable(round);

        Instant shownAt = Instant.now();
        Instant revealAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);

        apply(new GameEvent.RoundStartedEvent(gameId, currentRound, shownAt, revealAt));
    }

    /** Révèle les réponses et arme le chrono. */
    @CommandHandler
    public void handle(GameCommand.RevealQuestionCommand command) {
        requireInProgress();
        RoundEntity round = rounds.get(currentRound);
        requireRevealable(round);

        Instant revealedAt = Instant.now();
        Instant answerDeadlineAt = revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS);

        apply(new GameEvent.QuestionRevealedEvent(gameId, currentRound, revealedAt, answerDeadlineAt));
    }

    /**
     * Réponse d'un joueur à la manche courante, au temps retenu ({@link Rules#retainedAnswerMs}). Un renvoi d'une
     * réponse déjà enregistrée (requête perdue puis rejouée par le client) est sans effet.
     */
    @CommandHandler
    public void handle(GameCommand.AnswerQuestionCommand command) {
        requirePlayerId(command.playerId());
        requireTimestamp(command.timestamp());
        requireInProgress();
        ParticipantEntity participant = requireParticipant(command.playerId());
        RoundEntity round = requireCurrentRound(command.round());
        if (round.hasAnswered(participant.getId())) {
            return;
        }
        requireAnswerable(round);
        long retainedMs = requireInTime(round, command.timestamp(), command.clientElapsedMs());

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

        for (ParticipantEntity participant : participants.values()) {
            if (round.hasAnswered(participant.getId())) {
                continue;
            }
            apply(round.answer(gameId, participant, null, round.getAnswerDeadlineAt()));
        }
    }

    /** Clôt la manche courante. */
    @CommandHandler
    public void handle(GameCommand.CloseRoundCommand command) {
        requireInProgress();
        RoundEntity round = rounds.get(currentRound);
        requireAnswerable(round);

        RoundIdentifier nextRound = currentRound.next();
        Instant closedAt = Instant.now();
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
        participants.put(ParticipantIdentifier.PLAYER_1,
                new ParticipantEntity(ParticipantIdentifier.PLAYER_1, event.player1Id(), event.player1Name(), PlayerType.HUMAN));
        participants.put(ParticipantIdentifier.PLAYER_2,
                new ParticipantEntity(ParticipantIdentifier.PLAYER_2, event.player2Id(), event.player2Name(), event.player2Type()));
        List<QuestionSnapshot> questions = event.questions();
        for (RoundIdentifier type : RoundIdentifier.values()) {
            rounds.put(type, new RoundEntity(type, new QuestionEntity(questions.get(type.ordinal()))));
        }
    }

    @EventSourcingHandler
    void on(GameEvent.GameStartedEvent event) {
        status = GameStatus.IN_PROGRESS;
    }

    @EventSourcingHandler
    void on(GameEvent.RoundStartedEvent event) {
        rounds.get(event.round()).show();
    }

    @EventSourcingHandler
    void on(GameEvent.QuestionRevealedEvent event) {
        rounds.get(event.round()).reveal(event.revealedAt(), event.answerDeadlineAt());
    }

    @EventSourcingHandler
    void on(GameEvent.QuestionAnsweredEvent event) {
        RoundEntity round = rounds.get(event.round());
        ParticipantEntity participant = requireParticipant(event.playerId());
        round.answeredBy(participant.getId());
        participant.record(event.pointsEarned(), event.correct(), event.timeMs(), round.getQuestion().isIllustrated());
    }

    @EventSourcingHandler
    void on(GameEvent.RoundClosedEvent event) {
        rounds.get(event.closedRound()).close();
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

    private static void requireTopic(GameIdentifier gameId, TopicIdentifier topicId) {
        if (topicId == null) {
            throw new GameProblems.MissingTopicProblem(gameId);
        }
    }

    private static void requireParticipant(GameIdentifier gameId, ParticipantIdentifier participantId,
                                           PlayerIdentifier playerId) {
        if (playerId == null) {
            throw new GameProblems.MissingParticipantProblem(gameId, participantId);
        }
    }

    private static void requireQuestions(GameIdentifier gameId, TopicIdentifier topicId, List<QuestionSnapshot> questions) {
        int available = questions == null ? 0 : questions.size();
        if (available < Rules.TOTAL_ROUNDS) {
            throw new GameProblems.NotEnoughQuestionsProblem(gameId, topicId, available);
        }
    }

    private void requirePlayerId(PlayerIdentifier playerId) {
        if (playerId == null) {
            throw new GameProblems.MissingPlayerIdProblem(gameId);
        }
    }

    private void requireTimestamp(Instant timestamp) {
        if (timestamp == null) {
            throw new GameProblems.MissingTimestampProblem(gameId);
        }
    }

    private void requireInProgress() {
        if (status != GameStatus.IN_PROGRESS) {
            throw new GameProblems.GameNotInProgressProblem(gameId, String.valueOf(status));
        }
    }

    private ParticipantEntity requireParticipant(PlayerIdentifier playerId) {
        return participants.values().stream()
                .filter(participant -> participant.is(playerId))
                .findFirst()
                .orElseThrow(() -> new GameProblems.ParticipantNotInGameProblem(gameId, playerId));
    }

    private RoundEntity requireCurrentRound(RoundIdentifier round) {
        if (round != currentRound) {
            throw new GameProblems.RoundMismatchProblem(gameId, String.valueOf(round), String.valueOf(currentRound));
        }
        return rounds.get(round);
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

    /** Le temps retenu de la réponse, si elle tient dans le chrono et sa grâce. */
    private long requireInTime(RoundEntity round, Instant receivedAt, Long clientElapsedMs) {
        long serverElapsedMs = Duration.between(round.getRevealedAt(), receivedAt).toMillis();
        long retainedMs = Rules.retainedAnswerMs(clientElapsedMs, serverElapsedMs);
        if (receivedAt.isAfter(round.getAnswerDeadlineAt().plusMillis(Rules.ANSWER_GRACE_MS))
                || retainedMs > Rules.ANSWER_WINDOW_MS) {
            throw new GameProblems.AnswerAfterDeadlineProblem(gameId, round.getId().name(), retainedMs);
        }
        return retainedMs;
    }

    // ── Lectures de l'état ──

    private boolean isOver() {
        return status == GameStatus.FINISHED || status == GameStatus.CANCELED;
    }

    private PlayerIdentifier winnerByScore() {
        ParticipantEntity first = participants.get(ParticipantIdentifier.PLAYER_1);
        ParticipantEntity second = participants.get(ParticipantIdentifier.PLAYER_2);
        if (first.getScore() == second.getScore()) {
            return null;
        }
        return first.getScore() > second.getScore() ? first.getPlayerId() : second.getPlayerId();
    }

    private GameEvent.GameEndedEvent ended(PlayerIdentifier winnerId, Instant endedAt) {
        ParticipantEntity first = participants.get(ParticipantIdentifier.PLAYER_1);
        ParticipantEntity second = participants.get(ParticipantIdentifier.PLAYER_2);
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
