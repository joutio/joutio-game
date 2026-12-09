package com.joutio.game.domain.exception;

import com.joutio.game.domain.model.Rules;
import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Problèmes de validation des value objects de game : ils ne portent pas la partie. */
public interface GameValueProblems {

    class NotEnoughQuestionsProblem extends BaseProblem {
        public NotEnoughQuestionsProblem(int available) {
            super("urn:joutio:game:notEnoughQuestions", ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Not enough questions",
                    available + " prepared questions, " + Rules.TOTAL_ROUNDS + " required",
                    Map.of("available", available, "required", Rules.TOTAL_ROUNDS));
        }
    }

    class PlayerNameEmptyProblem extends BaseProblem {
        public PlayerNameEmptyProblem() {
            super("urn:joutio:game:playerNameEmpty", ProblemCategory.VALIDATION, "Empty player name",
                    "A player name must not be blank", Map.of());
        }
    }

    class InvalidQuestionSnapshotProblem extends BaseProblem {
        public InvalidQuestionSnapshotProblem(String detail) {
            super("urn:joutio:game:invalidQuestionSnapshot", ProblemCategory.VALIDATION, "Invalid question snapshot",
                    detail, Map.of());
        }
    }
}
