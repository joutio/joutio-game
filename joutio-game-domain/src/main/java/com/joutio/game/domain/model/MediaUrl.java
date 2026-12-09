package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

/** L'adresse de l'image d'une question. */
public record MediaUrl(String value) implements ValueObject {

    public MediaUrl {
        if (value == null || value.isBlank()) {
            throw new GameValueProblems.InvalidQuestionSnapshotProblem("An image URL must not be blank");
        }
    }
}
