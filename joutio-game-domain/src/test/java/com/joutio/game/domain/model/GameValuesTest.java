package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameValueProblems;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;

class GameValuesTest {

    @Test
    void playerName_blank_isRejected() {
        assertThrows(GameValueProblems.PlayerNameEmptyProblem.class, () -> new PlayerName(" "));
    }

    @Test
    void questionAnswers_needAnAnswerPerChoice() {
        Map<Choice, String> threeAnswers = Map.of(Choice.A, "A", Choice.B, "B", Choice.C, "C");

        assertThrows(GameValueProblems.InvalidQuestionSnapshotProblem.class, () -> new QuestionAnswers(threeAnswers));
    }

    @Test
    void questionContents_needALanguage() {
        assertThrows(GameValueProblems.InvalidQuestionSnapshotProblem.class, () -> new QuestionContents(Map.of()));
    }
}
