package com.joutio.game.domain.model;

/**
 * Bilan des duels terminés entre deux joueurs, du point de vue du premier
 * ({@link com.joutio.game.domain.query.GameQuery.GetHeadToHeadQuery}).
 */
public record HeadToHead(int played, int wins, int losses, int draws) {
}
