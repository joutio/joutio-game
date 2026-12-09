package com.joutio.game.domain.identifier;

import org.jmolecules.ddd.types.Identifier;

/**
 * Identifiant d'un {@code ParticipantEntity} dans sa partie : sa place. Le premier joueur est humain, le second humain
 * ou bot.
 */
public enum ParticipantIdentifier implements Identifier {
    PLAYER_1,
    PLAYER_2;

    public ParticipantIdentifier opponent() {
        if (this == PLAYER_1) {
            return PLAYER_2;
        }
        return PLAYER_1;
    }
}
