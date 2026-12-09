package com.joutio.game.domain.query;

/** Issue d'une partie pour un joueur ; filtre {@code outcome} de son historique. */
public enum GameOutcome {
    WIN,
    LOSS,
    DRAW,
    IN_PROGRESS,
    CANCELLED
}
