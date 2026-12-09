package com.joutio.game.domain.model;

import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Une question de theme, figée au moment où la salle prépare la partie : ses contenus par langue, son image, sa
 * difficulté et sa bonne réponse. La partie ne relit jamais theme, comme pour {@link PlayerProgressSnapshot}.
 */
public record QuestionSnapshot(
        QuestionIdentifier questionId,
        Map<Language, QuestionContent> translations,
        @Nullable String imageUrl,
        @Nullable String difficulty,
        Choice correctAnswer
) implements ValueObject {
}
