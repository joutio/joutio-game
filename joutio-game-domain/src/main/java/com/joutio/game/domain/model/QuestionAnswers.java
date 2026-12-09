package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

/** Les quatre réponses d'une question dans une langue, une par {@link Choice}. */
public record QuestionAnswers(Map<Choice, String> values) implements ValueObject {

    public QuestionAnswers {
        if (values == null || !values.keySet().containsAll(EnumSet.allOf(Choice.class))) {
            throw new GameValueProblems.InvalidQuestionSnapshotProblem("A question needs an answer for each choice");
        }
        values = Map.copyOf(new EnumMap<>(values));
    }
}
