package com.joutio.game.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** Les contenus d'une question, un par langue, au moins un. */
public record QuestionContents(Map<Language, QuestionContent> values) implements ValueObject {

    public QuestionContents {
        if (values == null || values.isEmpty()) {
            throw new GameValueProblems.InvalidQuestionSnapshotProblem("A question needs a content in one language");
        }
        values = Map.copyOf(values);
    }

    public @Nullable QuestionContent in(Language language) {
        return values.get(language);
    }
}
