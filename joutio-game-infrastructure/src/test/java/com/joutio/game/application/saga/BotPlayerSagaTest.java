package com.joutio.game.application.saga;

import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.Rules;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.test.saga.SagaTestFixture;
import org.hamcrest.CustomTypeSafeMatcher;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

class BotPlayerSagaTest {

    private static final GameIdentifier GAME_ID = new GameIdentifier("game-1");
    private static final PlayerIdentifier HUMAN = new PlayerIdentifier("player-1");
    private static final PlayerIdentifier BOT = new PlayerIdentifier("bot");

    private final SagaTestFixture<BotPlayerSaga> fixture = new SagaTestFixture<>(BotPlayerSaga.class);

    @Test
    void humanGame_hasNoBot() {
        fixture.givenNoPriorActivity()
                .whenPublishingA(created(PlayerType.HUMAN))
                .expectActiveSagas(0);
    }

    @Test
    void theBotAnswersTheRevealedRoundAsAPlayerWithinItsWindow() {
        Instant revealedAt = fixture.currentTime();

        fixture.givenAPublished(created(PlayerType.BOT))
                .andThenAPublished(revealed(revealedAt))
                .whenTimeElapses(Duration.ofMillis(BotDifficulty.HARD.maxAnswerDelayMillis()))
                .expectDispatchedCommandsMatching(new CustomTypeSafeMatcher<List<CommandMessage<?>>>("la réponse du bot") {
                    @Override
                    protected boolean matchesSafely(List<CommandMessage<?>> commands) {
                        if (commands.size() != 1
                                || !(commands.getFirst().getPayload() instanceof GameCommand.AnswerQuestionCommand answer)) {
                            return false;
                        }
                        long delayMs = Duration.between(revealedAt, answer.timestamp()).toMillis();
                        return answer.playerId().equals(BOT)
                                && answer.round() == RoundIdentifier.ROUND_1
                                && answer.clientElapsedMs() == null
                                && delayMs >= BotDifficulty.HARD.minAnswerDelayMillis()
                                && delayMs <= BotDifficulty.HARD.maxAnswerDelayMillis();
                    }
                });
    }

    @Test
    void theGameEndingCancelsThePendingAnswer() {
        Instant revealedAt = fixture.currentTime();

        fixture.givenAPublished(created(PlayerType.BOT))
                .andThenAPublished(revealed(revealedAt))
                .whenPublishingA(new GameEvent.GameCancelledEvent(GAME_ID,
                        CancelReason.GAME_STALLED, revealedAt))
                .expectNoScheduledDeadlines()
                .expectActiveSagas(0);
    }

    private GameEvent.GameCreatedEvent created(PlayerType opponent) {
        List<QuestionSnapshot> questions = IntStream.range(0, Rules.TOTAL_ROUNDS)
                .mapToObj(index -> new QuestionSnapshot(new QuestionIdentifier("question-" + index), Map.of(), null, null,
                        Choice.B))
                .toList();
        return new GameEvent.GameCreatedEvent(GAME_ID, new TopicIdentifier("topic-1"), HUMAN, "Alpha", BOT, "Bot",
                opponent, questions, BotDifficulty.HARD, null, null, fixture.currentTime());
    }

    private static GameEvent.QuestionRevealedEvent revealed(Instant revealedAt) {
        return new GameEvent.QuestionRevealedEvent(GAME_ID, RoundIdentifier.ROUND_1, revealedAt,
                revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS));
    }
}
