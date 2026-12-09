package com.joutio.game.domain.model;

/** Motif d'annulation d'une partie. */
public enum CancelReason {
    /** Un joueur a quitté la salle avant le début. */
    PLAYER_CANCELLED,
    /** Filet des 24 h : la partie n'a jamais démarré. */
    GAME_EXPIRED,
    /** Filet du balayeur : la partie a perdu ses deadlines avec son pod. */
    GAME_STALLED,
    /** Le compte d'un joueur a été supprimé. */
    ACCOUNT_DELETED
}
