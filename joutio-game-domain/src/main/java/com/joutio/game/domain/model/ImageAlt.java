package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

/** La description de l'image d'une question dans une langue, pour les lecteurs d'écran. */
public record ImageAlt(String value) implements ValueObject {

    public ImageAlt {
        if (value == null || value.isBlank()) {
            throw new GameValueProblems.InvalidQuestionSnapshotProblem("An image description must not be blank");
        }
    }
}
