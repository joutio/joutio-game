package com.joutio.game.domain.model;

import org.jmolecules.ddd.types.ValueObject;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Contenu localisé d'une question de duel : texte, réponses A-D et description de l'image.
 */
public record QuestionContent(
        String text,
        Map<Choice, String> answers,
        /** Description de l'image dans cette langue (lecteurs d'écran) ; {@code null} si absente. */
        @Nullable String imageAlt
) implements ValueObject {
}
