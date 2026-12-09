package com.joutio.game;

import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.GameQuestions;
import com.joutio.game.domain.model.QuestionAnswers;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.QuestionText;
import com.joutio.game.domain.model.Rules;
import com.joutio.microservice.core.domain.model.i18n.Language;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Données de test partagées : une question par manche, bonne réponse {@code correctAnswer}. */
public final class GameFixtures {

    private GameFixtures() {
    }

    public static GameQuestions questions(Choice correctAnswer) {
        QuestionAnswers answers = new QuestionAnswers(Map.of(Choice.A, "A", Choice.B, "B", Choice.C, "C", Choice.D, "D"));
        List<QuestionSnapshot> questions = IntStream.range(0, Rules.TOTAL_ROUNDS)
                .mapToObj(index -> new QuestionSnapshot(
                        new QuestionIdentifier("question-" + index),
                        new QuestionContents(Map.of(
                                Language.FR,
                                new QuestionContent(new QuestionText("Question " + index), answers, null))),
                        null,
                        null,
                        correctAnswer))
                .toList();
        return new GameQuestions(questions);
    }
}
