package com.joutio.game.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;
import com.joutio.game.domain.identifier.GameIdentifier;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/** Base des problèmes métier de game : chacun porte la partie concernée. */
@Getter
public abstract class GameProblem extends BaseProblem {

    private final GameIdentifier gameId;

    protected GameProblem(
            GameIdentifier gameId,
            String type,
            ProblemCategory category,
            String title,
            String detail,
            Map<String, Object> context) {
        super(
                type,
                category,
                title,
                detail,
                mergeContext(context, gameId)
        );
        this.gameId = gameId;
    }

    protected GameProblem(
            GameIdentifier gameId,
            String type,
            String title,
            String detail,
            Map<String, Object> context) {
        this(
                gameId,
                type,
                ProblemCategory.BUSINESS_INVALID_COMMAND,
                title,
                detail,
                context
        );
    }

    protected GameProblem(
            GameIdentifier gameId,
            String type,
            String title,
            String detail) {
        this(
                gameId,
                type,
                ProblemCategory.BUSINESS_INVALID_COMMAND,
                title,
                detail,
                null
        );
    }

    protected GameProblem(
            GameIdentifier gameId,
            String type,
            String title) {
        this(
                gameId,
                type,
                title,
                null,
                null
        );
    }

    private static Map<String, Object> mergeContext(Map<String, Object> context, GameIdentifier gameId) {
        Map<String, Object> merged = new HashMap<>();
        if (context != null) {
            merged.putAll(context);
        }
        merged.put("gameId", String.valueOf(gameId));
        return merged;
    }

}
