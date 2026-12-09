package com.joutio.game.domain.exception;

import com.joutio.game.domain.query.Game;
import com.joutio.microservice.core.domain.exception.ProblemCategory;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.Rules;

import java.util.Map;

/** Problèmes métier de game : un cas précis par classe. */
public interface GameProblems {

    // ── Création ──

    class MissingTopicProblem extends GameProblem {
        public MissingTopicProblem(GameIdentifier gameId) {
            super(gameId, "urn:joutio:game:missingTopic",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic required",
                    "A topic is required to create game " + gameId, null);
        }
    }

    class MissingParticipantProblem extends GameProblem {
        public MissingParticipantProblem(GameIdentifier gameId, ParticipantIdentifier participantId) {
            super(gameId, "urn:joutio:game:missingParticipant",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Participant required",
                    participantId.name() + " is required to create game " + gameId,
                    Map.of("participantId", participantId.name()));
        }
    }

    class MissingPlayerIdProblem extends GameProblem {
        public MissingPlayerIdProblem(GameIdentifier gameId) {
            super(gameId, "urn:joutio:game:missingPlayerId",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Player ID required",
                    "A player ID is required to perform this action on game " + gameId, null);
        }
    }


    class MissingTimestampProblem extends GameProblem {
        public MissingTimestampProblem(GameIdentifier gameId) {
            super(gameId, "urn:joutio:game:missingTimestamp",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Timestamp required",
                    "A timestamp is required to answer a question in game " + gameId, null);
        }
    }

    class NotEnoughQuestionsProblem extends GameProblem {
        public NotEnoughQuestionsProblem(GameIdentifier gameId, TopicIdentifier topicId, int available) {
            super(gameId, "urn:joutio:game:notEnoughQuestions",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Not enough questions",
                    "Topic " + topicId + " has " + available + " prepared questions, "
                            + Rules.TOTAL_ROUNDS + " required to create game " + gameId,
                    Map.of("topicId", String.valueOf(topicId), "available", available,
                            "required", Rules.TOTAL_ROUNDS));
        }
    }

    // ── Lookup ──

    class GameNotFoundProblem extends GameProblem {
        public GameNotFoundProblem(GameIdentifier gameId) {
            super(gameId, "urn:joutio:game:notFound",
                    ProblemCategory.BUSINESS_RESOURCE_MISSING,
                    "Game not found",
                    "The game " + gameId + " was not found", null);
        }
    }

    class ParticipantNotInGameProblem extends GameProblem {
        public ParticipantNotInGameProblem(GameIdentifier gameId, PlayerIdentifier playerId) {
            super(gameId, "urn:joutio:game:participantNotInGame",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Participant not in game",
                    "Player " + playerId + " is not a participant of game " + gameId,
                    Map.of("playerId", String.valueOf(playerId)));
        }
    }

    // ── Rounds ──

    class GameNotInProgressProblem extends GameProblem {
        public GameNotInProgressProblem(GameIdentifier gameId, String currentStatus) {
            super(gameId, "urn:joutio:game:notInProgress",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Game is not in progress",
                    "Game " + gameId + " is in status " + currentStatus + " but must be IN_PROGRESS",
                    Map.of("currentStatus", currentStatus));
        }
    }

    class RoundNotStartableProblem extends GameProblem {
        public RoundNotStartableProblem(GameIdentifier gameId, String round, String currentStatus) {
            super(gameId, "urn:joutio:game:roundNotStartable",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Round cannot be started",
                    "Round " + round + " is in status " + currentStatus + " and cannot be started",
                    Map.of("round", round, "currentStatus", currentStatus));
        }
    }

    /** La manche courante n'accepte pas de réponse : réponses pas encore révélées, ou manche close. */
    /**
     * Réponse hors délai : reçue après la grâce de {@code answerDeadlineAt}, ou dont le temps retenu dépasse le chrono.
     * La manche l'enregistre comme une non-réponse à son expiration.
     */
    class AnswerAfterDeadlineProblem extends GameProblem {
        public AnswerAfterDeadlineProblem(GameIdentifier gameId, String round, long retainedMs) {
            super(gameId, "urn:joutio:game:answerAfterDeadline",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Answer after deadline",
                    "The answer to round " + round + " in game " + gameId + " arrived after the deadline",
                    Map.of("round", round, "retainedMs", retainedMs));
        }
    }

    class RoundNotRevealedProblem extends GameProblem {
        public RoundNotRevealedProblem(GameIdentifier gameId, String round, String currentStatus) {
            super(gameId, "urn:joutio:game:roundNotRevealed",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Round is not answerable",
                    "Round " + round + " in game " + gameId + " is in status " + currentStatus
                            + " and cannot accept answers yet",
                    Map.of("round", round, "currentStatus", currentStatus));
        }
    }

    /**
     * La révélation a été demandée sur un round qui n'affiche pas encore sa question.
     */
    class RoundNotRevealableProblem extends GameProblem {
        public RoundNotRevealableProblem(GameIdentifier gameId, String round, String currentStatus) {
            super(gameId, "urn:joutio:game:roundNotRevealable",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Round cannot be revealed",
                    "Round " + round + " in game " + gameId + " is in status " + currentStatus
                            + " and cannot be revealed",
                    Map.of("round", round, "currentStatus", currentStatus));
        }
    }

    /**
     * Réponse destinée à une autre manche que la manche courante (renvoi tardif après la clôture).
     */
    class RoundMismatchProblem extends GameProblem {
        public RoundMismatchProblem(GameIdentifier gameId, String round, String currentRound) {
            super(gameId, "urn:joutio:game:roundMismatch",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Round is not the current one",
                    "Answer for round " + round + " in game " + gameId + " while the current round is " + currentRound,
                    Map.of("round", round, "currentRound", currentRound));
        }
    }
}
