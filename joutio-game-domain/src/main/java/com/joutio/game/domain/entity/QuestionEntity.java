package com.joutio.game.domain.entity;

import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.QuestionSnapshot;

import com.joutio.game.domain.aggregate.GameAggregate;
import lombok.Getter;
import org.jmolecules.ddd.types.Entity;

/**
 * La question posée à une manche, telle que la partie la juge : la bonne réponse et le fait qu'elle soit illustrée. Ses
 * contenus voyagent dans {@link QuestionSnapshot}, le value object des messages, et restent hors de l'agrégat.
 */
@Getter
public class QuestionEntity implements Entity<GameAggregate, QuestionIdentifier> {

    private final QuestionIdentifier id;
    private final Choice correctAnswer;
    private final boolean illustrated;

    public QuestionEntity(QuestionSnapshot question) {
        this.id = question.questionId();
        this.correctAnswer = question.correctAnswer();
        this.illustrated = question.imageUrl() != null && !question.imageUrl().isBlank();
    }

    public boolean isCorrect(Choice choice) {
        return choice != null && choice == correctAnswer;
    }
}
