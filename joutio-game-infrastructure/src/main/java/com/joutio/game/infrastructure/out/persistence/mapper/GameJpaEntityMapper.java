package com.joutio.game.infrastructure.out.persistence.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.ImageAlt;
import com.joutio.game.domain.model.MediaUrl;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import com.joutio.game.domain.model.QuestionAnswers;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionDifficulty;
import com.joutio.game.domain.model.QuestionText;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameParticipant;
import com.joutio.game.domain.query.GameRound;
import com.joutio.game.domain.query.RoundAnswer;
import com.joutio.game.infrastructure.out.persistence.entity.GameJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.GameParticipantJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.GameRoundJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.QuestionContentJson;
import com.joutio.game.infrastructure.out.persistence.entity.RoundAnswerJpaEntity;
import com.joutio.microservice.core.domain.model.i18n.Language;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** {@link Game} ↔ lignes {@code game_entry}, {@code game_participant}, {@code round_entry}, {@code round_answer}. */
public final class GameJpaEntityMapper {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<Map<Language, QuestionContentJson>> TRANSLATIONS = new TypeReference<>() {};

    private GameJpaEntityMapper() {
    }

    // ── Lecture ──

    public static Game toDomain(GameJpaEntity entity) {
        List<GameParticipant> participants = new ArrayList<>();
        for (GameParticipantJpaEntity participant : entity.getParticipants()) {
            participants.add(toDomain(participant));
        }
        List<GameRound> rounds = new ArrayList<>();
        for (GameRoundJpaEntity round : entity.getRounds()) {
            rounds.add(toDomain(round));
        }

        return Game.builder()
                .gameId(new GameIdentifier(entity.getGameId()))
                .version(entity.getVersion())
                .topicId(new TopicIdentifier(entity.getTopicId()))
                .participants(List.copyOf(participants))
                .botDifficulty(entity.getBotDifficulty())
                .status(entity.getStatus())
                .winnerId(nullablePlayer(entity.getWinnerId()))
                .forfeiterId(nullablePlayer(entity.getForfeiterId()))
                .cancelReason(entity.getCancelReason())
                .createdAt(entity.getCreatedAt())
                .startedAt(entity.getStartedAt())
                .firstRoundAt(entity.getFirstRoundAt())
                .endedAt(entity.getEndedAt())
                .rounds(List.copyOf(rounds))
                .build();
    }

    private static GameParticipant toDomain(GameParticipantJpaEntity entity) {
        PlayerProgressSnapshot progress = null;
        if (entity.getRating() != null) {
            progress = new PlayerProgressSnapshot(entity.getRating());
        }
        return new GameParticipant(
                entity.getParticipantId(),
                new PlayerIdentifier(entity.getPlayerId()),
                new PlayerName(entity.getPlayerName()),
                entity.getPlayerType(),
                progress,
                entity.getScore()
        );
    }

    private static GameRound toDomain(GameRoundJpaEntity entity) {
        MediaUrl imageUrl = null;
        if (entity.getImageUrl() != null) {
            imageUrl = new MediaUrl(entity.getImageUrl());
        }
        QuestionDifficulty difficulty = null;
        if (entity.getDifficulty() != null) {
            difficulty = QuestionDifficulty.valueOf(entity.getDifficulty());
        }
        List<RoundAnswer> answers = new ArrayList<>();
        for (RoundAnswerJpaEntity answer : entity.getAnswers()) {
            answers.add(new RoundAnswer(answer.getParticipantId(), answer.getChoice(), answer.getPoints(),
                    answer.getTimeMs()));
        }

        return GameRound.builder()
                .round(entity.getRound())
                .questionId(new QuestionIdentifier(entity.getQuestionId()))
                .correctAnswer(entity.getCorrectAnswer())
                .translations(readTranslations(entity.getTranslationsJson()))
                .imageUrl(imageUrl)
                .difficulty(difficulty)
                .status(entity.getStatus())
                .answers(List.copyOf(answers))
                .shownAt(entity.getShownAt())
                .revealAt(entity.getRevealAt())
                .revealedAt(entity.getRevealedAt())
                .answerDeadlineAt(entity.getAnswerDeadlineAt())
                .closedAt(entity.getClosedAt())
                .nextRoundAt(entity.getNextRoundAt())
                .build();
    }

    // ── Écriture ──

    public static GameJpaEntity toEntity(Game game) {
        GameJpaEntity entity = new GameJpaEntity();
        entity.setGameId(game.gameId().value());
        entity.setVersion(game.version());
        entity.setTopicId(game.topicId().value());
        entity.setBotDifficulty(game.botDifficulty());
        entity.setStatus(game.status());
        entity.setWinnerId(value(game.winnerId()));
        entity.setForfeiterId(value(game.forfeiterId()));
        entity.setCancelReason(game.cancelReason());
        entity.setCreatedAt(game.createdAt());
        entity.setStartedAt(game.startedAt());
        entity.setFirstRoundAt(game.firstRoundAt());
        entity.setEndedAt(game.endedAt());
        entity.setLastScheduledAt(lastScheduledAt(game));
        for (GameParticipant participant : game.participants()) {
            entity.getParticipants().add(toEntity(game, participant, entity));
        }
        for (GameRound round : game.rounds()) {
            entity.getRounds().add(toEntity(game, round, entity));
        }
        return entity;
    }

    private static GameParticipantJpaEntity toEntity(Game game, GameParticipant participant, GameJpaEntity parent) {
        GameParticipant opponent = game.participant(participant.participantId().opponent());

        GameParticipantJpaEntity entity = new GameParticipantJpaEntity();
        entity.setId(game.gameId().value() + "-" + participant.participantId().name());
        entity.setGame(parent);
        entity.setParticipantId(participant.participantId());
        entity.setPlayerId(participant.playerId().value());
        entity.setPlayerName(participant.name().value());
        entity.setPlayerType(participant.type());
        if (participant.progress() != null) {
            entity.setRating(participant.progress().rating());
        }
        entity.setScore(participant.score());
        entity.setOpponentId(opponent.playerId().value());
        entity.setOpponentType(opponent.type().name());
        entity.setTopicId(game.topicId().value());
        entity.setOutcome(game.outcomeFor(participant.playerId()).name());
        entity.setStatus(game.status());
        entity.setCreatedAt(game.createdAt());
        return entity;
    }

    private static GameRoundJpaEntity toEntity(Game game, GameRound round, GameJpaEntity parent) {
        GameRoundJpaEntity entity = new GameRoundJpaEntity();
        entity.setId(game.gameId().value() + "-" + round.round().name());
        entity.setGame(parent);
        entity.setRound(round.round());
        entity.setQuestionId(round.questionId().value());
        entity.setCorrectAnswer(round.correctAnswer());
        entity.setTranslationsJson(writeTranslations(round.translations()));
        if (round.imageUrl() != null) {
            entity.setImageUrl(round.imageUrl().value());
        }
        if (round.difficulty() != null) {
            entity.setDifficulty(round.difficulty().name());
        }
        entity.setStatus(round.status());
        entity.setShownAt(round.shownAt());
        entity.setRevealAt(round.revealAt());
        entity.setRevealedAt(round.revealedAt());
        entity.setAnswerDeadlineAt(round.answerDeadlineAt());
        entity.setClosedAt(round.closedAt());
        entity.setNextRoundAt(round.nextRoundAt());
        for (RoundAnswer answer : round.answers()) {
            RoundAnswerJpaEntity answerEntity = new RoundAnswerJpaEntity();
            answerEntity.setId(entity.getId() + "-" + answer.participantId().name());
            answerEntity.setRound(entity);
            answerEntity.setParticipantId(answer.participantId());
            answerEntity.setPlayerId(game.participant(answer.participantId()).playerId().value());
            answerEntity.setChoice(answer.choice());
            answerEntity.setPoints(answer.points());
            answerEntity.setTimeMs(answer.timeMs());
            entity.getAnswers().add(answerEntity);
        }
        return entity;
    }

    /** Le dernier instant prévu d'une phase de la partie : intro, affichage, révélation, échéance, manche suivante. */
    private static Instant lastScheduledAt(Game game) {
        Stream<Instant> gameInstants = Stream.of(game.createdAt(), game.startedAt(), game.firstRoundAt());
        Stream<Instant> roundInstants = game.rounds().stream()
                .flatMap(round -> Stream.of(round.shownAt(), round.revealAt(), round.answerDeadlineAt(),
                        round.closedAt(), round.nextRoundAt()));
        return Stream.concat(gameInstants, roundInstants)
                .filter(Objects::nonNull)
                .max(Instant::compareTo)
                .orElseThrow();
    }

    private static String value(PlayerIdentifier playerId) {
        if (playerId == null) {
            return null;
        }
        return playerId.value();
    }

    private static PlayerIdentifier nullablePlayer(String value) {
        if (value == null) {
            return null;
        }
        return new PlayerIdentifier(value);
    }

    private static String writeTranslations(QuestionContents translations) {
        Map<Language, QuestionContentJson> stored = new EnumMap<>(Language.class);
        for (Map.Entry<Language, QuestionContent> translation : translations.values().entrySet()) {
            QuestionContent content = translation.getValue();
            String imageAlt = null;
            if (content.imageAlt() != null) {
                imageAlt = content.imageAlt().value();
            }
            stored.put(translation.getKey(), new QuestionContentJson(
                    content.text().value(),
                    content.answers().values(),
                    imageAlt));
        }
        try {
            return JSON.writeValueAsString(stored);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Impossible de sérialiser les contenus de la manche", error);
        }
    }

    private static QuestionContents readTranslations(String json) {
        Map<Language, QuestionContentJson> stored;
        try {
            stored = JSON.readValue(json, TRANSLATIONS);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Impossible de désérialiser les contenus de la manche", error);
        }
        Map<Language, QuestionContent> translations = new EnumMap<>(Language.class);
        for (Map.Entry<Language, QuestionContentJson> translation : stored.entrySet()) {
            QuestionContentJson content = translation.getValue();
            ImageAlt imageAlt = null;
            if (content.imageAlt() != null) {
                imageAlt = new ImageAlt(content.imageAlt());
            }
            translations.put(translation.getKey(), new QuestionContent(
                    new QuestionText(content.text()),
                    new QuestionAnswers(content.answers()),
                    imageAlt));
        }
        return new QuestionContents(translations);
    }
}
