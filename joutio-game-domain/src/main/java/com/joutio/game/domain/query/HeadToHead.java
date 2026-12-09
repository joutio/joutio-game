package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
/**
 * Bilan des duels terminés entre deux joueurs, du point de vue du premier
 * ({@link GameQuery.GetHeadToHeadQuery}).
 */
@QueryModel
public record HeadToHead(int played, int wins, int losses, int draws) {
}
