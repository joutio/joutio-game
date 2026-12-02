package com.joutio.game.domain.model;

import java.util.List;

/** Une page de l'historique d'un joueur ({@link PlayerGameResponse}). */
public record PlayerHistoryResponse(List<PlayerGameResponse> content, int page, int size, long totalElements,
                                    int totalPages) {
}
