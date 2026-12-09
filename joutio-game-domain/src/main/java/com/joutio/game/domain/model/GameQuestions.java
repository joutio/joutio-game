package com.joutio.game.domain.model;

import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.List;

/** Les questions de la partie, une par manche, dans l'ordre des manches. */
public record GameQuestions(List<QuestionSnapshot> values) implements ValueObject {

    public GameQuestions {
        if (values == null || values.size() != Rules.TOTAL_ROUNDS) {
            int available = 0;
            if (values != null) {
                available = values.size();
            }
            throw new GameValueProblems.NotEnoughQuestionsProblem(available);
        }
        values = List.copyOf(values);
    }

    public QuestionSnapshot of(RoundIdentifier round) {
        return values.get(round.ordinal());
    }
}
