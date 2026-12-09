package com.joutio.game.domain.identifier;

import lombok.Getter;
import org.jmolecules.ddd.types.Identifier;

/** Identifiant d'une manche ({@code RoundEntity}) dans sa partie : son rang, la septième rapportant double. */
@Getter
public enum RoundIdentifier implements Identifier {
    ROUND_1(false),
    ROUND_2(false),
    ROUND_3(false),
    ROUND_4(false),
    ROUND_5(false),
    ROUND_6(false),
    ROUND_7(true);

    private final boolean bonus;

    RoundIdentifier(boolean bonus) {
        this.bonus = bonus;
    }

    /** La manche suivante, {@code null} après la dernière. */
    public RoundIdentifier next() {
        RoundIdentifier[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}
