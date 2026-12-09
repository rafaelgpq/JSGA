package com.rafaelgpq.jsga.selection;

import java.util.Locale;
import java.util.Objects;

/**
 * Maps packed-engine selection names to new policy objects. Names are trimmed and normalized with the root locale; these policies operate on minimization selection fitness and are separate from the generic parent-index API.
 */
public class SelectionFactory {
    /**
     * Creates a new tournament, roulette, rank or stochastic universal sampling selector. Only tournament consumes the numeric parameter; the other policies ignore it.
     * @param selectionType one of tournament, roulette, rank or sus, ignoring case and surrounding whitespace
     * @param parameter tournament fraction, finite and strictly positive up to one; ignored for other selectors
     * @return new packed-population selection policy
     * @throws NullPointerException if the selection name is null
     * @throws IllegalArgumentException if the name is unsupported or the tournament fraction is invalid
     */
    public static Selection create(String selectionType, double parameter) {
        String type = Objects.requireNonNull(selectionType, "Selection type must not be null.")
                .trim().toLowerCase(Locale.ROOT);
        switch (type) {
            case "tournament":
                return new TournamentSelector(parameter);
            case "roulette":
                return new RouletteSelector();
            case "rank":
                return new RankSelector();
            case "sus":
                return new StochasticUniversalSamplingSelector();
            default:
                throw new IllegalArgumentException("Unsupported selection type: '" + selectionType + "'.");
        }
    }
}
