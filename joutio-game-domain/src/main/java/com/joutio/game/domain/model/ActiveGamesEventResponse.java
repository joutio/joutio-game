package com.joutio.game.domain.model;

/** Événements de la liste des parties en cours d'un joueur, versionnés par le compteur de sa liste. */
public sealed interface ActiveGamesEventResponse {

    /** Une partie du joueur est créée. */
    record Started(ActiveGamesResponse.ActiveGameResponse game) implements ActiveGamesEventResponse {
    }

    /** Une partie du joueur se termine ou est annulée. */
    record Ended(String gameId) implements ActiveGamesEventResponse {
    }
}
