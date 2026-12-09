package com.joutio.game.application.saga;

import com.joutio.game.domain.model.Choice;
import com.joutio.game.GameFixtures;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Rules;
import org.axonframework.test.saga.SagaTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;

/**
 * Test in-memory de l'orchestration {@link GameFlowSaga} via {@link SagaTestFixture}. La partie
 * démarre immédiatement à la création : la saga n'émet aucune commande à la création (elle
 * planifie l'expiration), puis l'intro ({@code MATCH_INTRO}) déclenche le premier round.
 *
 * <p>Déterminisme : les commandes émises par les deadlines reprennent les instants portés par les événements, jamais
 * l'horloge ni un aléa.
 */
class GameFlowSagaTest {

    private static final GameIdentifier GAME_ID = new GameIdentifier("game-1");
    private static final PlayerIdentifier PLAYER_1 = new PlayerIdentifier("player-1");
    private static final PlayerIdentifier PLAYER_2 = new PlayerIdentifier("player-2");

    private final SagaTestFixture<GameFlowSaga> fixture =
            new SagaTestFixture<>(GameFlowSaga.class);

    @Test
    void gameCreated_dispatchesNoCommand() {
        fixture.givenNoPriorActivity()
                .whenPublishingA(gameCreated(PlayerType.HUMAN))
                .expectNoDispatchedCommands();
    }

    @Test
    void roundExpired_expiresTheRevealedRound() {
        Instant revealedAt = fixture.currentTime();
        GameEvent.QuestionRevealedEvent revealed = revealed(revealedAt);

        fixture.givenAPublished(gameCreated(PlayerType.HUMAN))
                .andThenAPublished(revealed)
                // L'expiration attend la grâce des réponses retardées par le réseau.
                .whenTimeAdvancesTo(revealed.answerDeadlineAt().plusMillis(Rules.ANSWER_GRACE_MS))
                .expectDispatchedCommands(new GameCommand.ExpireRoundCommand(GAME_ID, RoundIdentifier.ROUND_1));
    }

    @Test
    void roundExpiry_waitsForTheAnswerGrace() {
        Instant revealedAt = fixture.currentTime();
        GameEvent.QuestionRevealedEvent revealed = revealed(revealedAt);

        fixture.givenAPublished(gameCreated(PlayerType.HUMAN))
                .andThenAPublished(revealed)
                .whenTimeAdvancesTo(revealed.answerDeadlineAt())
                .expectNoDispatchedCommands();
    }

    private GameEvent.GameCreatedEvent gameCreated(PlayerType player2Type) {
        return new GameEvent.GameCreatedEvent(
                GAME_ID,
                new TopicIdentifier("topic-1"),
                PLAYER_1,
                new PlayerName("Alpha"),
                PLAYER_2,
                new PlayerName("Bravo"),
                player2Type,
                GameFixtures.questions(Choice.A),
                player2Type == PlayerType.BOT ? BotDifficulty.NORMAL : null,
                null,
                null,
                fixture.currentTime()
        );
    }

    private static GameEvent.QuestionRevealedEvent revealed(Instant revealedAt) {
        return new GameEvent.QuestionRevealedEvent(
                GAME_ID,
                RoundIdentifier.ROUND_1,
                revealedAt,
                revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS)
        );
    }
}
