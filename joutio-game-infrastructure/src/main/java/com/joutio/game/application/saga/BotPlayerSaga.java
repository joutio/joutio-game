package com.joutio.game.application.saga;

import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import lombok.Getter;
import lombok.Setter;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.deadline.DeadlineManager;
import org.axonframework.deadline.annotation.DeadlineHandler;
import org.axonframework.modelling.saga.EndSaga;
import org.axonframework.modelling.saga.SagaEventHandler;
import org.axonframework.modelling.saga.SagaLifecycle;
import org.axonframework.modelling.saga.StartSaga;
import org.axonframework.spring.stereotype.Saga;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Le bot joue comme un joueur : à chaque révélation, il tire sa réponse ({@link BotAnswer}) et l'envoie en
 * {@code AnswerQuestionCommand} à l'instant tiré. La partie ne sait pas qu'il est un bot.
 *
 * <p>Une saga ne se rejoue pas : le tirage n'est fait qu'une fois, et la réponse est gardée dans son état jusqu'à son
 * envoi.</p>
 */
@Saga
@ProcessingGroup("bot-player-saga")
public class BotPlayerSaga {

    @Autowired
    private transient CommandGateway commandGateway;

    @Autowired
    private transient DeadlineManager deadlineManager;

    @Getter
    @Setter
    private GameIdentifier gameId;

    @Getter
    @Setter
    private PlayerIdentifier botId;

    @Getter
    @Setter
    private BotDifficulty difficulty;

    /** Bonne réponse de chaque manche : le bot connaît les réponses, sa difficulté décide s'il se trompe. */
    @Getter
    @Setter
    private Map<RoundIdentifier, Choice> correctAnswers = new HashMap<>();

    @Getter
    @Setter
    private BotAnswer answer;

    @Getter
    @Setter
    private String answerDeadlineId;

    @StartSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameCreatedEvent event) {
        if (event.player2Type() != PlayerType.BOT) {
            SagaLifecycle.end();
            return;
        }
        this.gameId = event.gameId();
        this.botId = event.player2Id();
        this.difficulty = BotDifficulty.fromOrDefault(event.botDifficulty());
        List<QuestionSnapshot> questions = event.questions();
        for (int index = 0; index < questions.size(); index++) {
            correctAnswers.put(RoundIdentifier.values()[index], questions.get(index).correctAnswer());
        }
    }

    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.QuestionRevealedEvent event) {
        Choice correctAnswer = correctAnswers.get(event.round());
        this.answer = BotAnswer.draw(event.round(), difficulty, correctAnswer, event.revealedAt(),
                ThreadLocalRandom.current());
        this.answerDeadlineId = deadlineManager.schedule(answer.answerAt(), Deadline.BOT_ANSWERS);
    }

    @DeadlineHandler(deadlineName = Deadline.BOT_ANSWERS)
    public void onAnswerTime() {
        this.answerDeadlineId = null;
        commandGateway.send(new GameCommand.AnswerQuestionCommand(
                gameId,
                botId,
                answer.round(),
                answer.choice(),
                answer.answerAt(),
                null
        ));
    }

    @EndSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameEndedEvent event) {
        cancelAnswer();
    }

    @EndSaga
    @SagaEventHandler(associationProperty = "gameId")
    public void on(GameEvent.GameCancelledEvent event) {
        cancelAnswer();
    }

    private void cancelAnswer() {
        if (answerDeadlineId != null) {
            deadlineManager.cancelSchedule(Deadline.BOT_ANSWERS, answerDeadlineId);
            answerDeadlineId = null;
        }
    }
}
