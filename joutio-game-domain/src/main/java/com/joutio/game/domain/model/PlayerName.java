package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.jmolecules.ddd.types.ValueObject;

/** Le nom affiché d'un joueur, figé à la création de la partie. */
public record PlayerName(String value) implements ValueObject {

    public PlayerName {
        if (value == null || value.isBlank()) {
            throw new GameValueProblems.PlayerNameEmptyProblem();
        }
    }
}
