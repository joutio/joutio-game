package com.joutio.game.domain.model;

import com.joutio.game.domain.identifier.QuestionIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * Une question de theme, figée au moment où la salle prépare la partie : ses contenus par langue, son image, sa
 * difficulté et sa bonne réponse. La partie ne relit jamais theme, comme pour {@link PlayerProgressSnapshot}.
 */
public record QuestionSnapshot(
        QuestionIdentifier questionId,
        QuestionContents translations,
        @Nullable MediaUrl imageUrl,
        @Nullable QuestionDifficulty difficulty,
        Choice correctAnswer
) implements ValueObject {

    public boolean illustrated() {
        return imageUrl != null;
    }
}
