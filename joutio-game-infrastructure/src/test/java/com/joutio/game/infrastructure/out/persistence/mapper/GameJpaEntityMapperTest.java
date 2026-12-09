package com.joutio.game.infrastructure.out.persistence.mapper;

import com.joutio.game.domain.model.QuestionText;
import com.joutio.game.domain.model.QuestionDifficulty;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionAnswers;
import com.joutio.game.domain.model.MediaUrl;
import com.joutio.game.domain.model.ImageAlt;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameParticipant;
import com.joutio.game.domain.query.GameRound;
import com.joutio.game.domain.query.RoundAnswer;
import com.joutio.game.infrastructure.out.persistence.entity.GameJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.GameParticipantJpaEntity;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameJpaEntityMapperTest {

    private static final Instant T0 = Instant.parse("2026-12-08T10:00:00Z");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");

    @Test
    void roundTripsTheGameWithItsParticipantsRoundsAndAnswers() {
        Game game = finishedGame();

        assertEquals(game, GameJpaEntityMapper.toDomain(GameJpaEntityMapper.toEntity(game)));
    }

    @Test
    void writesEachParticipantFromItsOwnSide() {
        GameJpaEntity entity = GameJpaEntityMapper.toEntity(finishedGame());

        GameParticipantJpaEntity alice = participant(entity, "alice");
        GameParticipantJpaEntity bob = participant(entity, "bob");
        assertEquals("WIN", alice.getOutcome());
        assertEquals("bob", alice.getOpponentId());
        assertEquals("LOSS", bob.getOutcome());
        assertEquals("alice", bob.getOpponentId());
        assertEquals("HUMAN", bob.getOpponentType());
    }

    @Test
    void keepsTheLastScheduledInstantForTheSweeper() {
        GameJpaEntity entity = GameJpaEntityMapper.toEntity(finishedGame());

        assertEquals(T0.plusSeconds(30), entity.getLastScheduledAt());
    }

    private static GameParticipantJpaEntity participant(GameJpaEntity entity, String playerId) {
        return entity.getParticipants().stream()
                .filter(participant -> participant.getPlayerId().equals(playerId))
                .findFirst()
                .orElseThrow();
    }

    private static Game finishedGame() {
        GameRound round = GameRound.builder()
                .round(RoundIdentifier.ROUND_1)
                .questionId(new QuestionIdentifier("q-1"))
                .correctAnswer(Choice.A)
                .translations(new QuestionContents(Map.of(Language.FR, new QuestionContent(
                        new QuestionText("Capitale de la France ?"),
                        new QuestionAnswers(Map.of(Choice.A, "Paris", Choice.B, "Lyon", Choice.C, "Lille", Choice.D, "Nice")),
                        new ImageAlt("Une photo de Paris")))))
                .imageUrl(new MediaUrl("https://img.example/paris.jpg"))
                .difficulty(QuestionDifficulty.HARD)
                .status(RoundStatus.CLOSED)
                .answers(List.of(
                        new RoundAnswer(ParticipantIdentifier.PLAYER_1, Choice.A, 18, 2_000),
                        new RoundAnswer(ParticipantIdentifier.PLAYER_2, null, 0, 10_860)))
                .shownAt(T0.plusSeconds(6))
                .revealAt(T0.plusSeconds(8))
                .revealedAt(T0.plusSeconds(8))
                .answerDeadlineAt(T0.plusSeconds(19))
                .closedAt(T0.plusSeconds(20))
                .nextRoundAt(T0.plusSeconds(30))
                .build();

        return Game.builder()
                .gameId(new GameIdentifier("game-1"))
                .version(9)
                .topicId(new TopicIdentifier("topic-1"))
                .participants(List.of(
                        new GameParticipant(ParticipantIdentifier.PLAYER_1, ALICE, new PlayerName("Alice"), PlayerType.HUMAN,
                                new PlayerProgressSnapshot(1210), 18),
                        new GameParticipant(ParticipantIdentifier.PLAYER_2, BOB, new PlayerName("Bob"), PlayerType.HUMAN,
                                null, 0)))
                .status(GameStatus.FINISHED)
                .winnerId(ALICE)
                .createdAt(T0)
                .startedAt(T0)
                .firstRoundAt(T0.plusSeconds(6))
                .endedAt(T0.plusSeconds(21))
                .rounds(List.of(round))
                .build();
    }
}
