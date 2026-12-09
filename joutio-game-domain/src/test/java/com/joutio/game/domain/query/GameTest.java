package com.joutio.game.domain.query;

import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.GameQuestions;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import com.joutio.game.domain.model.QuestionAnswers;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionText;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.model.Rules;

import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    private static final Instant T0 = Instant.parse("2026-12-03T10:00:00Z");
    private static final GameIdentifier GAME = new GameIdentifier("game-1");
    private static final PlayerIdentifier P1 = new PlayerIdentifier("p1");
    private static final PlayerName ALPHA = new PlayerName("Alpha");
    private static final PlayerName BRAVO = new PlayerName("Bravo");
    private static final PlayerIdentifier P2 = new PlayerIdentifier("p2");

    @Test
    void startsWithOneRoundPerQuestionAtTheCreationSequence() {
        Game game = created();

        assertEquals(0, game.version());
        assertEquals(GameStatus.IN_PROGRESS, game.status());
        assertEquals(Rules.TOTAL_ROUNDS, game.rounds().size());
        assertTrue(game.rounds().stream().allMatch(round -> round.status() == RoundStatus.CREATED));
        assertEquals("Question 0", game.rounds().getFirst().translations().in(Language.FR).text().value());
        assertEquals(1200, game.participant(ParticipantIdentifier.PLAYER_1).progress().rating());
        assertEquals(Choice.B, game.rounds().getFirst().correctAnswer());
    }

    @Test
    void followsARoundFromItsDisplayToItsClosing() {
        Game game = created()
                .apply(new GameEvent.GameStartedEvent(GAME, T0, T0.plusSeconds(3)), 1)
                .apply(new GameEvent.RoundStartedEvent(GAME, RoundIdentifier.ROUND_1, T0.plusSeconds(3),
                        T0.plusSeconds(5)), 2)
                .apply(new GameEvent.QuestionRevealedEvent(GAME, RoundIdentifier.ROUND_1, T0.plusSeconds(5),
                        T0.plusSeconds(16)), 3)
                .apply(answered(P1, Choice.B, 18), 4)
                .apply(answered(P2, Choice.A, 0), 5)
                .apply(new GameEvent.RoundClosedEvent(GAME, RoundIdentifier.ROUND_1, RoundIdentifier.ROUND_2,
                        Choice.B, T0.plusSeconds(17), T0.plusSeconds(20)), 6);

        GameRound round = game.rounds().getFirst();
        assertEquals(6, game.version());
        assertEquals(T0.plusSeconds(3), game.firstRoundAt());
        assertEquals(RoundStatus.CLOSED, round.status());
        assertEquals(T0.plusSeconds(3), round.shownAt());
        assertEquals(T0.plusSeconds(5), round.revealAt());
        assertEquals(T0.plusSeconds(16), round.answerDeadlineAt());
        assertEquals(T0.plusSeconds(20), round.nextRoundAt());
        assertEquals(List.of(
                new RoundAnswer(ParticipantIdentifier.PLAYER_1, Choice.B, 18, 3_000),
                new RoundAnswer(ParticipantIdentifier.PLAYER_2, Choice.A, 0, 3_000)
        ), round.answers());
        assertEquals(18, game.participant(ParticipantIdentifier.PLAYER_1).score());
        assertEquals(0, game.participant(ParticipantIdentifier.PLAYER_2).score());
    }

    @Test
    void endsWithTheForfeit() {
        Game game = created()
                .apply(new GameEvent.GameForfeitedEvent(GAME, P2, T0.plusSeconds(30)), 1)
                .apply(new GameEvent.GameEndedEvent(GAME, P1, P1, ALPHA, P2, BRAVO, new TopicIdentifier("topic-1"), 40, 10,
                        2, 1, 1, 0, 0, 0, T0.plusSeconds(30)), 2);

        assertEquals(GameStatus.FINISHED, game.status());
        assertEquals(P2, game.forfeiterId());
        assertEquals(P1, game.winnerId());
        assertEquals(T0.plusSeconds(30), game.endedAt());
    }

    @Test
    void keepsTheCancellationReason() {
        Game game = created().apply(new GameEvent.GameCancelledEvent(GAME, CancelReason.GAME_STALLED, T0.plusSeconds(60)), 1);

        assertEquals(GameStatus.CANCELED, game.status());
        assertEquals(CancelReason.GAME_STALLED, game.cancelReason());
    }

    private static Game created() {
        return Game.created(new GameEvent.GameCreatedEvent(GAME, new TopicIdentifier("topic-1"), P1, ALPHA, P2, BRAVO,
                PlayerType.HUMAN, questions(), null, new PlayerProgressSnapshot(1200),
                new PlayerProgressSnapshot(1100), T0), 0);
    }

    private static GameEvent.QuestionAnsweredEvent answered(PlayerIdentifier player, Choice choice, int points) {
        return new GameEvent.QuestionAnsweredEvent(GAME, RoundIdentifier.ROUND_1, new QuestionIdentifier("question-0"), player,
                PlayerType.HUMAN, choice, choice == Choice.B, T0.plusSeconds(8), points, 3_000);
    }

    private static GameQuestions questions() {
        QuestionAnswers answers = new QuestionAnswers(Map.of(Choice.A, "A", Choice.B, "B", Choice.C, "C", Choice.D, "D"));
        List<QuestionSnapshot> questions = IntStream.range(0, Rules.TOTAL_ROUNDS)
                .mapToObj(index -> new QuestionSnapshot(
                        new QuestionIdentifier("question-" + index),
                        new QuestionContents(Map.of(
                                Language.FR,
                                new QuestionContent(new QuestionText("Question " + index), answers, null))),
                        null,
                        null,
                        Choice.B))
                .toList();
        return new GameQuestions(questions);
    }
}
