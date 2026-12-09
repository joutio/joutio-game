package com.joutio.game.application.saga;

import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.Rules;
import lombok.Getter;
import lombok.Setter;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.deadline.DeadlineManager;
import org.axonframework.deadline.annotation.DeadlineHandler;
import org.axonframework.modelling.saga.EndSaga;
import org.axonframework.modelling.saga.SagaEventHandler;
import org.axonframework.modelling.saga.StartSaga;
import org.axonframework.spring.stereotype.Saga;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Orchestration du cycle de vie d'une partie :
 * <ul>
 *   <li>la partie démarre immédiatement à sa création (présence garantie en amont par le
 *       salon/l'appariement côté {@code joutio-matchmaking}) ;</li>
 *   <li>les deadlines de phase sont planifiées aux instants absolus portés par les événements ;</li>
 *   <li>à l'échéance d'une manche, {@code ExpireRoundCommand} enregistre une réponse vide pour chaque joueur qui n'a
 *       pas répondu. Le bot est un joueur comme un autre, joué par {@link BotPlayerSaga}.</li>
 * </ul>
 *
 * <p>Le serveur est seule source de vérité du temps. Déterministe : ni {@code Random} ni
 * {@code Instant.now()}, un rejeu prend les mêmes décisions.
 */
@Saga
@ProcessingGroup("game-flow-saga")
public class GameFlowSaga {

    private static final Logger logger = LoggerFactory.getLogger(GameFlowSaga.class);

    @Autowired
    private transient CommandGateway commandGateway;

    @Autowired
    private transient DeadlineManager deadlineManager;

    @Getter
    @Setter
    private GameIdentifier gameId;

    /** La partie a démarré : l'expiration la clôture au lieu de l'annuler. */
    @Getter
    @Setter
    private boolean started;

    @Getter
    @Setter
    private String expiredDeadlineId;

    @Getter
    @Setter
    private RoundIdentifier currentRound;

    @Getter
    @Setter
    private int answersInCurrentRound;

    @Getter
    @Setter
    private String matchIntroDeadlineId;

    @Getter
    @Setter
    private String questionRevealDeadlineId;

    @Getter
    @Setter
    private String roundDeadlineId;

    @Getter
    @Setter
    private String nextRoundDeadlineId;


    @StartSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameCreatedEvent event) {
        this.gameId = event.gameId();
        this.expiredDeadlineId = deadlineManager.schedule(
                event.createdAt().plus(Deadline.GAME_EXPIRED_TIMEOUT),
                Deadline.GAME_EXPIRED
        );
    }

    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameStartedEvent event) {
        this.started = true;
        matchIntroDeadlineId = deadlineManager.schedule(
                event.firstRoundAt(),
                Deadline.MATCH_INTRO
        );
    }

    @DeadlineHandler(deadlineName = Deadline.MATCH_INTRO)
    public void onMatchIntro() {
        commandGateway.send(new GameCommand.StartRoundCommand(gameId));
    }

    /**
     * Filet de sécurité : une partie ni terminée ni annulée sous {@code GAME_EXPIRED_TIMEOUT}
     * est close d'office (annulation avant démarrage, clôture au score en cours de jeu).
     */
    @DeadlineHandler(deadlineName = Deadline.GAME_EXPIRED)
    public void onGameExpired() {
        logger.warn("Partie expirée après {}: gameId={}", Deadline.GAME_EXPIRED_TIMEOUT, gameId);
        if (started) {
            commandGateway.send(new GameCommand.EndGameCommand(gameId));
            return;
        }
        commandGateway.send(new GameCommand.CancelGameCommand(gameId, CancelReason.GAME_EXPIRED));
    }

    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.RoundStartedEvent event) {
        this.currentRound = event.round();

        questionRevealDeadlineId = deadlineManager.schedule(
                event.revealAt(),
                Deadline.QUESTION_REVEAL
        );
    }

    @DeadlineHandler(deadlineName = Deadline.QUESTION_REVEAL)
    public void onQuestionReveal() {
        commandGateway.send(new GameCommand.RevealQuestionCommand(gameId));
    }

    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.QuestionRevealedEvent event) {
        this.currentRound = event.round();
        this.answersInCurrentRound = 0;

        // L'expiration attend la grâce : une réponse partie à temps mais retardée par le réseau peut encore arriver.
        roundDeadlineId = deadlineManager.schedule(
                event.answerDeadlineAt().plusMillis(Rules.ANSWER_GRACE_MS),
                Deadline.ROUND_EXPIRED
        );
    }


    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.QuestionAnsweredEvent event) {
        answersInCurrentRound++;
        if (answersInCurrentRound >= 2) {
            cancelRoundDeadlines();
            commandGateway.send(new GameCommand.CloseRoundCommand(gameId));
        }
    }

    @DeadlineHandler(deadlineName = Deadline.ROUND_EXPIRED)
    public void onRoundExpired() {
        commandGateway.send(new GameCommand.ExpireRoundCommand(gameId, currentRound));
    }

    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.RoundClosedEvent event) {
        cancelQuestionRevealDeadline();

        if (event.nextRound() != null) {
            nextRoundDeadlineId = deadlineManager.schedule(
                    event.nextRoundAt(),
                    Deadline.NEXT_ROUND_STARTS
            );
        } else {
            commandGateway.send(new GameCommand.EndGameCommand(gameId));
        }
    }

    @DeadlineHandler(deadlineName = Deadline.NEXT_ROUND_STARTS)
    public void onNextRoundStarts() {
        commandGateway.send(new GameCommand.StartRoundCommand(gameId));
    }

    @EndSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameEndedEvent event) {
        logger.info("Game ended: gameId={}, winnerId={}", gameId, event.winnerId());
        cancelAll();
    }

    @EndSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameCancelledEvent event) {
        cancelAll();
    }

    private void cancelAll() {
        cancelMatchIntroDeadline();
        cancelQuestionRevealDeadline();
        cancelRoundDeadlines();
        cancelNextRoundDeadline();
        cancelExpiredDeadline();
    }

    private void cancelMatchIntroDeadline() {
        if (matchIntroDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.MATCH_INTRO, matchIntroDeadlineId);
            matchIntroDeadlineId = null;
        }
    }

    private void cancelQuestionRevealDeadline() {
        if (questionRevealDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.QUESTION_REVEAL, questionRevealDeadlineId);
            questionRevealDeadlineId = null;
        }
    }

    private void cancelRoundDeadlines() {
        if (roundDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.ROUND_EXPIRED, roundDeadlineId);
            roundDeadlineId = null;
        }
    }

    private void cancelNextRoundDeadline() {
        if (nextRoundDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.NEXT_ROUND_STARTS, nextRoundDeadlineId);
            nextRoundDeadlineId = null;
        }
    }

    private void cancelExpiredDeadline() {
        if (expiredDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.GAME_EXPIRED, expiredDeadlineId);
            expiredDeadlineId = null;
        }
    }
}
