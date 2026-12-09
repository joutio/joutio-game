package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

/** L'énoncé d'une question dans une langue. */
public record QuestionText(String value) implements ValueObject {

    public QuestionText {
        if (value == null || value.isBlank()) {
            throw new GameValueProblems.InvalidQuestionSnapshotProblem("A question text must not be blank");
        }
    }
}
