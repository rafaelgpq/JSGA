    package com.rafaelgpq.jsga.evaluation;

    import com.rafaelgpq.jsga.diversity.FitnessSharingStrategy;
    import com.rafaelgpq.jsga.model.Individual;
    import com.rafaelgpq.jsga.model.Population;
    import com.rafaelgpq.jsga.track.StatisticsTracker;

    import java.util.List;
    import java.util.Objects;
    import java.util.function.Function;

    /**
     * Evaluates dirty packed-binary candidates and maintains their cached objective and selection fitness. Optionally reports successful evaluations to a statistics tracker or applies Hamming-distance fitness sharing. These two public construction paths are separate.
     */
    public class FitnessEvaluator {

        /**
         * Objective callback accepting the packed genome array.
         */
        private final FitnessFunction fitnessFunction;
        /**
         * Optional observer of successful objective calls; null disables callbacks.
         */
        private final StatisticsTracker stats;
        /**
         * Whether to recompute selection-facing fitness using niche sharing after evaluation.
         */
        private final boolean sharingEnabled;
        /**
         * Positive finite Hamming-distance radius when sharing is enabled.
         */
        private final double nicheRadius;

        /**
         * Creates an evaluator with optional statistics reporting and no fitness sharing.
         * @param fitnessFunction nonnull objective callback
         * @param stats statistics observer or null
         * @throws NullPointerException if the callback is null
         */
        public FitnessEvaluator(FitnessFunction fitnessFunction, StatisticsTracker stats) {
            this.fitnessFunction = Objects.requireNonNull(fitnessFunction, "Fitness function must not be null.");
            this.stats = stats;
            this.sharingEnabled = false;
            this.nicheRadius = 0.0;
        }

        /**
         * Creates an evaluator with optional fitness sharing and no statistics observer.
         * @param fitnessFunction nonnull boxed objective callback; must return a nonnull finite value
         * @param sharingEnabled whether to apply fitness sharing
         * @param nicheRadius Hamming-distance radius, positive and finite when sharing is enabled
         * @throws NullPointerException if the callback is null
         * @throws IllegalArgumentException if sharing is enabled with an invalid radius
         */
        public FitnessEvaluator(Function<byte[], Double> fitnessFunction, boolean sharingEnabled, double nicheRadius) {
            Objects.requireNonNull(fitnessFunction, "Fitness function must not be null.");
            this.fitnessFunction = gene -> Objects.requireNonNull(
                    fitnessFunction.apply(gene), "Fitness function must not return null.");
            this.stats = null;
            this.sharingEnabled = sharingEnabled;
            if (sharingEnabled && (!Double.isFinite(nicheRadius) || nicheRadius <= 0.0)) {
                throw new IllegalArgumentException("Niche radius must be a finite value greater than zero.");
            }
            this.nicheRadius = nicheRadius;
        }

        /**
         * Validates common positive logical length and packed-array sizes before invoking the objective. Evaluates only dirty individuals, stores the finite result in both fitness fields, clears the dirty flag and optionally updates statistics. Sharing, if enabled, adjusts selection fitness after the loop without additional objective calls. An empty population returns zero. A later objective failure may leave earlier individuals evaluated; the batch does not return a count in that case.
         * @param population allocated packed population
         * @return number of successful objective evaluations in this completed call
         * @throws NullPointerException if the population, a member, or a boxed objective result is null
         * @throws IllegalArgumentException if a genome shape is invalid or an objective value is nonfinite
         */
        public int evaluate(Population population) {
            Objects.requireNonNull(population, "Population must not be null.");
            List<Individual> individuals = population.getAll();
            if (individuals.isEmpty()) {
                return 0;
            }

            int geneLength = individuals.get(0).getGeneLength();
            if (geneLength <= 0) {
                throw new IllegalArgumentException("Gene length must be greater than zero.");
            }
            for (int i = 0; i < individuals.size(); i++) {
                Individual individual = Objects.requireNonNull(individuals.get(i),
                        "Population individual at index " + i + " must not be null.");
                if (individual.getGeneLength() != geneLength
                        || individual.getGene() == null
                        || individual.getGene().length != (geneLength + Byte.SIZE - 1) / Byte.SIZE) {
                    throw new IllegalArgumentException("Individual at index " + i
                            + " has an invalid gene length; expected " + geneLength + " bits.");
                }
            }
            int evaluated = 0;
            for (Individual ind : individuals) {
                if (ind.needsEvaluation()) {
                    double rawFitness = fitnessFunction.evaluate(ind.getGene());
                    if (!Double.isFinite(rawFitness)) {
                        throw new IllegalArgumentException("Fitness function must return a finite value.");
                    }
                    ind.setRawFitness(rawFitness);
                    ind.setFitness(rawFitness);
                    ind.setNeedsEvaluation(false);
                    evaluated++;

                    if (stats != null) {
                        stats.incrementTrials();
                        stats.updateBest(rawFitness);
                        stats.accumulateOnSum(rawFitness);
                        stats.accumulateOffSum(stats.getBest());

                        if (stats.shouldSaveBest()) {
                            stats.saveBest(ind);
                        }
                        if (stats.shouldDump()) {
                            stats.dumpCheckpoint();
                        }
                    }
                }
            }
            if (sharingEnabled) {
                new FitnessSharingStrategy(nicheRadius).apply(population, 0);
            }
            return evaluated;
        }

        /**
         * Primitive objective callback for packed-binary candidates.
         */
        public interface FitnessFunction {
            /**
             * Computes the objective from packed genome storage supplied by the evaluator.
             * @param gene packed genome bytes, not a defensive copy
             * @return finite raw objective value (minimized by the packed engine)
             */
            double evaluate(byte[] gene);
        }
    }
