package com.joutio.game.infrastructure.out.persistence.entity;

import com.joutio.game.domain.model.Choice;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** Le contenu d'une question dans une langue, tel que stocké en jsonb dans {@code round_entry.translations}. */
public record QuestionContentJson(String text, Map<Choice, String> answers, @Nullable String imageAlt) {
}
