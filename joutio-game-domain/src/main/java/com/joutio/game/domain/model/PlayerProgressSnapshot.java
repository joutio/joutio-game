package com.joutio.game.domain.model;

import org.jmolecules.ddd.types.ValueObject;

/**
 * L'Elo d'un joueur, figé par la salle à la création de la partie : l'écran de résultat montre l'Elo de la partie, pas
 * celui du compte aujourd'hui. Comme {@link QuestionSnapshot}, game ne le relit jamais à la source.
 */
public record PlayerProgressSnapshot(Integer rating) implements ValueObject {
}
