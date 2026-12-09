package com.joutio.game.domain.aggregate;

import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.exception.GameProblems;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Rules;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Test Axon in-memory de l'agrégat {@link GameAggregate} via {@link AggregateTestFixture}.
 *
 * <p>100 % in-memory : event store de l'agrégat en mémoire, aucun Postgres ni Axon Server.
 * Les questions sont portées par la commande (aucun port sortant). La partie démarre immédiatement
 * à la création (émission de {@code GameCreatedEvent} puis {@code GameStartedEvent}).</p>
 */
class GameAggregateTest {

    private static final GameIdentifier GAME_ID = new GameIdentifier("game-1");
    private static final TopicIdentifier TOPIC_ID = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier PLAYER_1 = new PlayerIdentifier("player-1");
    private static final PlayerIdentifier PLAYER_2 = new PlayerIdentifier("player-2");
    private static final PlayerProgressSnapshot PLAYER_1_PROGRESS = new PlayerProgressSnapshot(220);
    private static final PlayerProgressSnapshot PLAYER_2_PROGRESS = new PlayerProgressSnapshot(200);

    private final AggregateTestFixture<GameAggregate> fixture =
            new AggregateTestFixture<>(GameAggregate.class);

    @BeforeEach
    void setUp() {
        fixture.setReportIllegalStateChange(false);
    }

    @Test
    void createGame_appliesCreatedThenStarted() {
        fixture.givenNoPriorActivity()
                .when(createCommand())
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameCreatedEvent.class,
                        e -> ((GameEvent.GameCreatedEvent) e).gameId().equals(GAME_ID)))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameStartedEvent.class,
                        e -> ((GameEvent.GameStartedEvent) e).gameId().equals(GAME_ID)));
    }

    @Test
    void createGame_carriesPlayerProgressSnapshot() {
        fixture.givenNoPriorActivity()
                .when(createCommand())
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameCreatedEvent.class,
                        e -> {
                            GameEvent.GameCreatedEvent created = (GameEvent.GameCreatedEvent) e;
                            return PLAYER_1_PROGRESS.equals(created.player1Progress())
                                    && PLAYER_2_PROGRESS.equals(created.player2Progress());
                        }));
    }

    @Test
    void createGame_withFewerThanSevenQuestions_isRejected() {
        GameCommand.CreateGameCommand command = new GameCommand.CreateGameCommand(
                GAME_ID, TOPIC_ID, PLAYER_1, "Alpha", PLAYER_2, "Bravo",
                PlayerType.HUMAN, null,
                PLAYER_1_PROGRESS, PLAYER_2_PROGRESS,
                questions().subList(0, Rules.TOTAL_ROUNDS - 1));

        fixture.givenNoPriorActivity()
                .when(command)
                .expectException(GameProblems.NotEnoughQuestionsProblem.class);
    }

    @Test
    void createGame_withoutPlayer2_isRejected() {
        GameCommand.CreateGameCommand command = new GameCommand.CreateGameCommand(
                GAME_ID, TOPIC_ID, PLAYER_1, "Alpha", null, "Bravo",
                PlayerType.HUMAN, null,
                PLAYER_1_PROGRESS, PLAYER_2_PROGRESS, questions());

        fixture.givenNoPriorActivity()
                .when(command)
                .expectException(GameProblems.MissingParticipantProblem.class);
    }

    @Test
    void answerBeforeReveal_isRejected() {
        Instant shownAt = Instant.now();

        fixture.given(concat(created(), roundStarted(shownAt)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, shownAt.plusMillis(500), null))
                .expectException(GameProblems.RoundNotRevealedProblem.class);
    }

    @Test
    void revealBeforeQuestionShown_isRejected() {
        fixture.given(created())
                .when(new GameCommand.RevealQuestionCommand(GAME_ID))
                .expectException(GameProblems.RoundNotRevealableProblem.class);
    }

    @Test
    void revealQuestion_appliesQuestionRevealedEvent() {
        Instant shownAt = Instant.now();

        fixture.given(concat(created(), roundStarted(shownAt)))
                .when(new GameCommand.RevealQuestionCommand(GAME_ID))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.QuestionRevealedEvent.class,
                        e -> ((GameEvent.QuestionRevealedEvent) e).round() == RoundIdentifier.ROUND_1));
    }

    @Test
    void forfeitEndsGame_andOpponentWins() {
        fixture.given(created())
                .when(new GameCommand.ForfeitGameCommand(GAME_ID, PLAYER_2))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameEndedEvent.class,
                        e -> {
                            GameEvent.GameEndedEvent ended = (GameEvent.GameEndedEvent) e;
                            return PLAYER_1.equals(ended.winnerId());
                        }));
    }

    @Test
    void forfeitByNonPlayer_isRejected() {
        fixture.given(created())
                .when(new GameCommand.ForfeitGameCommand(GAME_ID, new PlayerIdentifier("stranger")))
                .expectException(GameProblems.ParticipantNotInGameProblem.class);
    }

    @Test
    void forfeit_whenNotInProgress_isRejected() {
        fixture.given(finished())
                .when(new GameCommand.ForfeitGameCommand(GAME_ID, PLAYER_1))
                .expectException(GameProblems.GameNotInProgressProblem.class);
    }

    @Test
    void answerAfterReveal_scoresFromRevealAndReportsCorrect() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant answeredAt = revealedAt.plusSeconds(2);

        fixture.given(concat(created(), roundStarted(shownAt), revealed(revealedAt)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, answeredAt, null))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.QuestionAnsweredEvent.class,
                        e -> {
                            GameEvent.QuestionAnsweredEvent answered = (GameEvent.QuestionAnsweredEvent) e;
                            return answered.correct()
                                    && answered.pointsEarned() == 18
                                    && answered.timeMs() == 2000;
                        }));
    }

    /** Latence montante : le temps déclaré par le client fait foi, borné par le temps serveur. */
    @Test
    void answer_retainsTheClientTimeBoundedByTheServerTime() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant receivedAt = revealedAt.plusMillis(2400);

        assertAnsweredIn(revealedAt, receivedAt, 2000L, 2000);
        // Le client ne peut pas se déclarer plus lent que le serveur ne l'a vu…
        assertAnsweredIn(revealedAt, receivedAt, 3000L, 2400);
        // …ni plus rapide qu'un humain : la triche ne gagne pas plus que la latence.
        assertAnsweredIn(revealedAt, receivedAt, 10L, (int) Rules.MIN_HUMAN_ANSWER_MS);
        // Client sans mesure : le temps serveur.
        assertAnsweredIn(revealedAt, receivedAt, null, 2400);
    }

    /** Réponse partie à temps mais arrivée pendant la grâce : acceptée avec le temps du client. */
    @Test
    void answer_withinTheGrace_isAcceptedWhenTheClientTimeFitsTheRound() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant receivedAt = revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS + 600);

        assertAnsweredIn(revealedAt, receivedAt, 9_700L, 9_700);
    }

    /** Le chrono part après l'apparition des réponses : 10,5 s après la révélation reste dans la manche. */
    @Test
    void answer_afterTenSecondsButWithinTheAppearance_isAccepted() {
        Instant revealedAt = Instant.now();
        Instant receivedAt = revealedAt.plusMillis(10_600);

        assertAnsweredIn(revealedAt, receivedAt, 10_500L, 10_500);
    }

    @Test
    void answer_afterTheGrace_isRejected() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant receivedAt = revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS + Rules.ANSWER_GRACE_MS + 1);

        fixture.given(concat(created(), roundStarted(shownAt), revealed(revealedAt)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, receivedAt, 5_000L))
                .expectException(GameProblems.AnswerAfterDeadlineProblem.class);
    }

    @Test
    void answer_withinTheGraceButOverTheRound_isRejected() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant receivedAt = revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS + 500);

        fixture.given(concat(created(), roundStarted(shownAt), revealed(revealedAt)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, receivedAt, Rules.ANSWER_WINDOW_MS + 300))
                .expectException(GameProblems.AnswerAfterDeadlineProblem.class);
    }

    private void assertAnsweredIn(Instant revealedAt, Instant receivedAt, Long clientElapsedMs, int expectedMs) {
        fixture.given(concat(created(), roundStarted(revealedAt.minusMillis(Rules.QUESTION_REVEAL_MS)), revealed(revealedAt)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, receivedAt, clientElapsedMs))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.QuestionAnsweredEvent.class,
                        e -> {
                            GameEvent.QuestionAnsweredEvent answered = (GameEvent.QuestionAnsweredEvent) e;
                            return answered.timeMs() == expectedMs
                                    && answered.answeredAt().equals(revealedAt.plusMillis(expectedMs));
                        }));
    }

    /** Requête perdue puis renvoyée : la réponse déjà enregistrée n'est pas rejouée ni refusée. */
    @Test
    void answer_resentForAnAlreadyAnsweredRound_isIgnored() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);

        fixture.given(concat(created(), roundStarted(shownAt), revealed(revealedAt),
                        new GameEvent.QuestionAnsweredEvent(GAME_ID, RoundIdentifier.ROUND_1, questions().get(0).questionId(),
                                PLAYER_1, PlayerType.HUMAN, Choice.A, true, revealedAt.plusSeconds(2), 18, 2000)))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_1, Choice.A, revealedAt.plusSeconds(3), null))
                .expectNoEvents();
    }

    /** Renvoi tardif d'une réponse de la manche précédente : jamais appliqué à la manche courante. */
    @Test
    void answer_forAnotherRound_isRejected() {
        Instant shownAt = Instant.now();

        fixture.given(concat(created(), roundStarted(shownAt), revealed(shownAt.plusMillis(Rules.QUESTION_REVEAL_MS))))
                .when(new GameCommand.AnswerQuestionCommand(
                        GAME_ID, PLAYER_1, RoundIdentifier.ROUND_2, Choice.A, shownAt.plusSeconds(4), null))
                .expectException(GameProblems.RoundMismatchProblem.class);
    }

    @Test
    void botAnswer_isAnOrdinaryAnswer() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);

        fixture.given(concat(created(PlayerType.BOT, BotDifficulty.NORMAL), roundStarted(shownAt), revealed(revealedAt)))
                .when(new GameCommand.AnswerQuestionCommand(GAME_ID, PLAYER_2, RoundIdentifier.ROUND_1, Choice.B,
                        revealedAt.plusSeconds(2), null))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        GameEvent.QuestionAnsweredEvent.class,
                        e -> {
                            GameEvent.QuestionAnsweredEvent answered = (GameEvent.QuestionAnsweredEvent) e;
                            return answered.playerId().equals(PLAYER_2)
                                    && answered.playerType() == PlayerType.BOT
                                    && answered.choice() == Choice.B
                                    && answered.timeMs() == 2000;
                        }));
    }

    @Test
    void expireRound_recordsAnEmptyAnswerForEachParticipantWhoDidNotAnswer() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        GameEvent.QuestionRevealedEvent revealed = revealed(revealedAt);

        fixture.given(concat(created(), roundStarted(shownAt), revealed))
                .when(new GameCommand.ExpireRoundCommand(GAME_ID, RoundIdentifier.ROUND_1))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.QuestionAnsweredEvent.class,
                        e -> {
                            GameEvent.QuestionAnsweredEvent answered = (GameEvent.QuestionAnsweredEvent) e;
                            return answered.playerId().equals(PLAYER_2)
                                    && answered.choice() == null
                                    && answered.answeredAt().equals(revealed.answerDeadlineAt());
                        }));
    }

    @Test
    void expireRound_forARoundNoLongerCurrent_isRejected() {
        Instant shownAt = Instant.now();
        fixture.given(concat(created(), roundStarted(shownAt), revealed(shownAt.plusMillis(Rules.QUESTION_REVEAL_MS))))
                .when(new GameCommand.ExpireRoundCommand(GAME_ID, RoundIdentifier.ROUND_2))
                .expectException(GameProblems.RoundMismatchProblem.class);
    }

    @Test
    void startRound_whenTheGameIsOver_isRejected() {
        fixture.given(finished())
                .when(new GameCommand.StartRoundCommand(GAME_ID))
                .expectException(GameProblems.GameNotInProgressProblem.class);
    }

    // ── Fixtures ──

    private static Object[] concat(Object[] base, Object... extra) {
        Object[] result = new Object[base.length + extra.length];
        System.arraycopy(base, 0, result, 0, base.length);
        System.arraycopy(extra, 0, result, base.length, extra.length);
        return result;
    }

    private GameCommand.CreateGameCommand createCommand() {
        return new GameCommand.CreateGameCommand(
                GAME_ID, TOPIC_ID, PLAYER_1, "Alpha", PLAYER_2, "Bravo",
                PlayerType.HUMAN, null,
                PLAYER_1_PROGRESS, PLAYER_2_PROGRESS, questions());
    }

    /** La partie naît démarrée : {@code GameCreatedEvent} puis {@code GameStartedEvent}. */
    private Object[] created() {
        return created(PlayerType.HUMAN, null);
    }

    private Object[] created(PlayerType player2Type, BotDifficulty botDifficulty) {
        Instant now = Instant.now();
        return new Object[]{
                new GameEvent.GameCreatedEvent(
                        GAME_ID, TOPIC_ID, PLAYER_1, "Alpha", PLAYER_2, "Bravo",
                        player2Type, questions(), botDifficulty,
                        PLAYER_1_PROGRESS, PLAYER_2_PROGRESS, now),
                new GameEvent.GameStartedEvent(GAME_ID, now, now.plusMillis(Rules.MATCH_INTRO_MS))
        };
    }

    private Object[] finished() {
        return concat(created(), ended());
    }

    private GameEvent.GameEndedEvent ended() {
        return new GameEvent.GameEndedEvent(
                GAME_ID,
                PLAYER_1,
                PLAYER_1, "Alpha",
                PLAYER_2, "Bravo",
                TOPIC_ID,
                20, 10,
                2, 1,
                1, 0,
                0, 0,
                Instant.now());
    }

    private GameEvent.RoundStartedEvent roundStarted(Instant shownAt) {
        return new GameEvent.RoundStartedEvent(
                GAME_ID,
                RoundIdentifier.ROUND_1,
                shownAt,
                shownAt.plusMillis(Rules.QUESTION_REVEAL_MS)
        );
    }

    @Test
    void endGame_countsCorrectAnswersOnImageQuestions() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant answeredAt = revealedAt.plusSeconds(2);

        fixture.given(concat(createdWithImages(), roundStarted(shownAt), revealed(revealedAt),
                        answeredCorrectlyByPlayer1(answeredAt)))
                .when(new GameCommand.EndGameCommand(GAME_ID))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameEndedEvent.class,
                        e -> {
                            GameEvent.GameEndedEvent ended = (GameEvent.GameEndedEvent) e;
                            return ended.player1ImageCorrectAnswers() == 1
                                    && ended.player2ImageCorrectAnswers() == 0;
                        }));
    }

    @Test
    void endGame_ignoresImageCountingWithoutIllustration() {
        Instant shownAt = Instant.now();
        Instant revealedAt = shownAt.plusMillis(Rules.QUESTION_REVEAL_MS);
        Instant answeredAt = revealedAt.plusSeconds(2);

        fixture.given(concat(created(), roundStarted(shownAt), revealed(revealedAt),
                        answeredCorrectlyByPlayer1(answeredAt)))
                .when(new GameCommand.EndGameCommand(GAME_ID))
                .expectEventsMatching(JoutioAxonMatchers.hasPayloadMatching(
                        GameEvent.GameEndedEvent.class,
                        e -> {
                            GameEvent.GameEndedEvent ended = (GameEvent.GameEndedEvent) e;
                            return ended.player1ImageCorrectAnswers() == 0
                                    && ended.player1CorrectAnswers() == 1;
                        }));
    }

    private GameEvent.QuestionRevealedEvent revealed(Instant revealedAt) {
        return new GameEvent.QuestionRevealedEvent(
                GAME_ID,
                RoundIdentifier.ROUND_1,
                revealedAt,
                revealedAt.plusMillis(Rules.ANSWER_WINDOW_MS)
        );
    }


    /** Même partie, mais toutes les questions sont **illustrées**. */
    private Object[] createdWithImages() {
        Instant now = Instant.now();
        return new Object[]{
                new GameEvent.GameCreatedEvent(
                        GAME_ID, TOPIC_ID, PLAYER_1, "Alpha", PLAYER_2, "Bravo",
                        PlayerType.HUMAN, imageQuestions(), null,
                        PLAYER_1_PROGRESS, PLAYER_2_PROGRESS, now),
                new GameEvent.GameStartedEvent(GAME_ID, now, now.plusMillis(Rules.MATCH_INTRO_MS))
        };
    }

    private static List<QuestionSnapshot> imageQuestions() {
        return questions().stream()
                .map(question -> new QuestionSnapshot(
                        question.questionId(),
                        question.translations(),
                        "https://media.joutio.com/wikipedia/illustration.png",
                        question.difficulty(),
                        question.correctAnswer()))
                .toList();
    }

    private static GameEvent.QuestionAnsweredEvent answeredCorrectlyByPlayer1(Instant answeredAt) {
        return new GameEvent.QuestionAnsweredEvent(
                GAME_ID, RoundIdentifier.ROUND_1, new QuestionIdentifier("question-0"), PLAYER_1,
                PlayerType.HUMAN, Choice.A, true, answeredAt, 10, 2000);
    }

    private static List<QuestionSnapshot> questions() {
        return IntStream.range(0, Rules.TOTAL_ROUNDS)
                .mapToObj(i -> new QuestionSnapshot(
                        new QuestionIdentifier("question-" + i),
                        Map.of(
                                Language.FR, new QuestionContent(
                                        "Question " + i,
                                        Map.of(
                                                Choice.A, "Réponse A",
                                                Choice.B, "Réponse B",
                                                Choice.C, "Réponse C",
                                                Choice.D, "Réponse D"), null),
                                Language.EN, new QuestionContent(
                                        "Question " + i,
                                        Map.of(
                                                Choice.A, "Answer A",
                                                Choice.B, "Answer B",
                                                Choice.C, "Answer C",
                                                Choice.D, "Answer D"), null)),
                        null,
                        null,
                        Choice.A))
                .toList();
    }
}
