package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.core.Recombination;
import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.init.ManualInitializer;
import com.rafaelgpq.jsga.init.RandomInitializer;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.problem.MaxOnesProblem;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.recombine.GeneticOperatorSupport;
import com.rafaelgpq.jsga.recombine.crossover.CrossoverFactory;
import com.rafaelgpq.jsga.recombine.mutation.MutationFactory;
import com.rafaelgpq.jsga.selection.TournamentSelector;
import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.GeneStringParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Advances fixed, independent packed MaxOnes populations on the calling thread.
 * Each successful advance finishes local evolution and any due migration before
 * exposing a new boundary.
 */
final class PersistentIslandRunner {

    record Settings(int populationSize, int geneLength, int islandCount, long rootSeed,
                    int migrationInterval, int migrationSize, double selectionPressure,
                    double crossoverRate, String mutationType, double mutationRate) {
        Settings {
            if (islandCount < 2 || islandCount > populationSize) {
                throw new IllegalArgumentException("Island count must be between two and the population size.");
            }
            GeneticOperatorSupport.requireGeneLength(geneLength);
            if (migrationInterval <= 0) {
                throw new IllegalArgumentException("Migration interval must be positive.");
            }
            if (migrationSize < 0 || migrationSize > populationSize) {
                throw new IllegalArgumentException("Migration size must be between zero and the population size.");
            }
            if (!Double.isFinite(selectionPressure) || selectionPressure <= 0.0 || selectionPressure > 1.0) {
                throw new IllegalArgumentException("Selection pressure must be finite, greater than zero and at most one.");
            }
            GeneticOperatorSupport.requireProbability("Crossover rate", crossoverRate);
            GeneticOperatorSupport.requireProbability("Mutation rate", mutationRate);
            if (!"bitflip".equals(mutationType) && !"gaussian".equals(mutationType)) {
                throw new IllegalArgumentException("Persistent islands support bitflip and gaussian mutation.");
            }
        }

        int islandSize(int id) {
            return populationSize / islandCount + (id < populationSize % islandCount ? 1 : 0);
        }
    }

    /** An island's earliest directly evaluated candidate at its best raw score. */
    record Best(int islandId, int epoch, int slot, int rawScore, String genome) {
    }

    /** Summary of current survivors, with an exact sum for a size-weighted aggregate mean. */
    record Statistics(long evaluations, int size, int minimum, int maximum, long scoreSum) {
        double mean() {
            return (double) scoreSum / size;
        }
    }

    /** A copy of one island's population and RNG state, owned by the snapshot recipient. */
    record IslandSnapshot(int id, Population population, long[] randomState, Best best, Statistics statistics) {
    }

    record Boundary(int completedEpoch, List<IslandSnapshot> islands, Best best, Statistics statistics) {
    }

    record RestoredIsland(Population population, long[] randomState, long evaluations, Best best) {
    }

    static final long RNG_INCREMENT = 0x9E3779B97F4A7C15L;
    private static final Comparator<Best> BEST_ORDER = Comparator.comparingInt(Best::rawScore)
            .thenComparingInt(Best::epoch)
            .thenComparingInt(Best::islandId)
            .thenComparingInt(Best::slot);

    private final Settings settings;
    private final FitnessEvaluator evaluator;
    private final List<Island> islands;
    private int completedEpoch;
    private boolean atBoundary;

    static PersistentIslandRunner random(Settings settings) {
        return new PersistentIslandRunner(settings, null, 0, null);
    }

    static PersistentIslandRunner manual(Settings settings, List<String> genes) {
        Objects.requireNonNull(settings, "Island settings must not be null.");
        if (genes == null || genes.size() != settings.populationSize()) {
            throw new IllegalArgumentException("Manual initialization requires one genome per population slot.");
        }
        for (String gene : genes) {
            if (gene == null || gene.length() != settings.geneLength() || !GeneStringParser.isValidGeneString(gene)) {
                throw new IllegalArgumentException("Manual genomes must be binary strings of the configured length.");
            }
        }
        return new PersistentIslandRunner(settings, List.copyOf(genes), 0, null);
    }

    /** Rebinds local operators to decoded RNG states without initialization or evaluation. */
    static PersistentIslandRunner restore(Settings settings, int epoch, List<RestoredIsland> decoded) {
        return new PersistentIslandRunner(settings, null, epoch, decoded);
    }

    private PersistentIslandRunner(Settings settings, List<String> genes, int epoch, List<RestoredIsland> decoded) {
        this.settings = Objects.requireNonNull(settings, "Island settings must not be null.");
        MaxOnesProblem objective = new MaxOnesProblem();
        evaluator = new FitnessEvaluator(gene -> objective.evaluate(gene, settings.geneLength()), null);
        islands = new ArrayList<>(settings.islandCount());
        int offset = 0;
        for (int id = 0; id < settings.islandCount(); id++) {
            int size = settings.islandSize(id);
            if (decoded != null) {
                RestoredIsland state = decoded.get(id);
                Island island = new Island(id, size, settings, StatefulRandom.restore(state.randomState()),
                        PopulationFactory.copy(state.population()));
                island.evaluations = state.evaluations();
                island.best = state.best();
                islands.add(island);
            } else {
                Island island = new Island(id, size, settings, new StatefulRandom(seedForIsland(settings.rootSeed(), id)),
                        PopulationFactory.create(size, settings.geneLength()));
                if (genes == null) {
                    new RandomInitializer(island.random).initialize(island.current);
                } else {
                    new ManualInitializer(genes.subList(offset, offset + size)).initialize(island.current);
                }
                evaluate(island, island.current, 0);
                islands.add(island);
            }
            offset += size;
        }
        validateBoundary();
        completedEpoch = epoch;
        atBoundary = true;
    }

    /** Emits the initial boundary for fresh runs and only newly completed boundaries on restart. */
    void runTo(int targetEpoch, boolean fresh, boolean trace, int checkpointInterval,
               PersistentIslandCheckpoint.Output output) throws IOException {
        requireBoundary();
        if (targetEpoch < completedEpoch) {
            throw new IllegalArgumentException("max.generations precedes the completed checkpoint epoch.");
        }
        Boundary boundary = snapshot();
        emit(boundary, fresh && trace, output != null && (fresh || completedEpoch == targetEpoch), output);
        while (completedEpoch < targetEpoch) {
            advance();
            boolean finished = completedEpoch == targetEpoch;
            boolean checkpointDue = output != null && (finished || completedEpoch % checkpointInterval == 0);
            if (trace || checkpointDue || finished) {
                boundary = snapshot();
                emit(boundary, trace, checkpointDue, output);
            }
        }
        print("Persistent islands complete", boundary.completedEpoch(), "aggregate", boundary.statistics(), boundary.best());
    }

    private static void emit(Boundary boundary, boolean trace, boolean checkpointDue,
                             PersistentIslandCheckpoint.Output output) throws IOException {
        if (checkpointDue) {
            output.write(boundary);
        }
        if (trace) {
            for (IslandSnapshot island : boundary.islands()) {
                print("Persistent islands boundary", boundary.completedEpoch(), "island=" + island.id(),
                        island.statistics(), island.best());
            }
            print("Persistent islands boundary", boundary.completedEpoch(), "aggregate",
                    boundary.statistics(), boundary.best());
        }
    }

    private static void print(String label, int epoch, String scope, Statistics stats, Best best) {
        System.out.printf(Locale.ROOT,
                "%s epoch=%d %s size=%d evaluations=%d min=%d max=%d mean=%s "
                        + "best=%s score=%d foundEpoch=%d foundIsland=%d foundSlot=%d%n",
                label, epoch, scope, stats.size(), stats.evaluations(), stats.minimum(), stats.maximum(), stats.mean(),
                best.genome(), best.rawScore(), best.epoch(), best.islandId(), best.slot());
    }

    /** Advances all islands once, then applies the migration scheduled for that epoch. */
    void advance() {
        requireBoundary();
        int epoch = Math.incrementExact(completedEpoch);
        atBoundary = false;
        for (Island island : islands) {
            island.selection.select(island.current, island.scratch, island.random);
            island.recombination.apply(island.scratch, epoch - 1, Integer.MAX_VALUE);
            evaluate(island, island.scratch, epoch);
            Population previous = island.current;
            island.current = island.scratch;
            island.scratch = previous;
        }
        if (epoch % settings.migrationInterval() == 0 && settings.migrationSize() > 0) {
            migrateRing(islands.stream().map(island -> island.current).toList(), settings.migrationSize());
        }
        validateBoundary();
        completedEpoch = epoch;
        atBoundary = true;
    }

    private void evaluate(Island island, Population population, int epoch) {
        BitSet dirty = new BitSet();
        for (int slot = 0; slot < population.size(); slot++) {
            if (population.get(slot).needsEvaluation()) {
                dirty.set(slot);
            }
        }
        island.evaluations = Math.addExact(island.evaluations, evaluator.evaluate(population));
        for (int slot = dirty.nextSetBit(0); slot >= 0; slot = dirty.nextSetBit(slot + 1)) {
            Individual candidate = population.get(slot);
            int rawScore = (int) candidate.getRawFitness();
            if (island.best == null || rawScore < island.best.rawScore()) {
                String genome = DebugUtils.toBinaryString(candidate.getGene(), settings.geneLength());
                island.best = new Best(island.id, epoch, slot, rawScore, genome);
            }
        }
    }

    /** Copies the ordered populations and RNG states without consuming draws or evaluations. */
    Boundary snapshot() {
        requireBoundary();
        List<IslandSnapshot> states = new ArrayList<>(islands.size());
        long evaluations = 0;
        long scoreSum = 0;
        int minimum = Integer.MAX_VALUE;
        int maximum = Integer.MIN_VALUE;
        Best best = islands.get(0).best;
        for (Island island : islands) {
            Statistics local = island.statistics();
            evaluations = Math.addExact(evaluations, local.evaluations());
            scoreSum = Math.addExact(scoreSum, local.scoreSum());
            minimum = Math.min(minimum, local.minimum());
            maximum = Math.max(maximum, local.maximum());
            if (BEST_ORDER.compare(island.best, best) < 0) {
                best = island.best;
            }
            states.add(new IslandSnapshot(island.id, PopulationFactory.copy(island.current),
                    island.random.snapshot(), island.best, local));
        }
        Statistics statistics = new Statistics(evaluations, settings.populationSize(), minimum, maximum, scoreSum);
        return new Boundary(completedEpoch, List.copyOf(states), best, statistics);
    }

    /**
     * Moves owned copies between already evaluated populations supplied in island order.
     * Each sender and recipient ranking is frozen before the first write.
     */
    static void migrateRing(List<Population> populations, int migrationSize) {
        if (migrationSize == 0) {
            return;
        }
        List<List<Individual>> outbound = new ArrayList<>(populations.size());
        List<List<Integer>> recipients = new ArrayList<>(populations.size());
        for (Population population : populations) {
            List<Individual> ranked = new ArrayList<>(population.getAll());
            // Stable sorts preserve local slot order among equal raw scores.
            ranked.sort(Comparator.comparingDouble(Individual::getRawFitness));
            outbound.add(ranked.stream().limit(migrationSize).map(Individual::clone).toList());
            Comparator<Integer> worstFirst = Comparator.comparingDouble(
                    (Integer slot) -> population.get(slot).getRawFitness()).reversed();
            recipients.add(IntStream.range(0, population.size()).boxed()
                    .sorted(worstFirst).limit(migrationSize).toList());
        }
        for (int source = 0; source < populations.size(); source++) {
            int destination = (source + 1) % populations.size();
            Population population = populations.get(destination);
            List<Individual> migrants = outbound.get(source);
            List<Integer> slots = recipients.get(destination);
            int count = Math.min(migrants.size(), slots.size());
            for (int i = 0; i < count; i++) {
                population.set(slots.get(i), migrants.get(i));
            }
        }
    }

    private void validateBoundary() {
        int length = settings.geneLength();
        int paddingStart = length % Byte.SIZE;
        int byteCount = length / Byte.SIZE + (paddingStart == 0 ? 0 : 1);
        for (Island island : islands) {
            if (island.current.size() != island.size || island.scratch.size() != island.size
                    || island.random.snapshot()[1] < 0) {
                throw new IllegalStateException("Island size or RNG draw count is invalid.");
            }
            for (Individual member : island.current.getAll()) {
                byte[] gene = member.getGene();
                if (member.getGeneLength() != length || gene.length != byteCount
                        || (paddingStart != 0 && (Byte.toUnsignedInt(gene[byteCount - 1]) >>> paddingStart) != 0)) {
                    throw new IllegalStateException("Island genome has invalid length or padding.");
                }
                double score = member.getRawFitness();
                if (member.needsEvaluation() || Double.compare(member.getFitness(), score) != 0
                        || score != (int) score || score < -length || score > 0) {
                    throw new IllegalStateException("Island boundary requires a clean MaxOnes score.");
                }
            }
        }
    }

    private void requireBoundary() {
        if (!atBoundary) {
            throw new IllegalStateException("The island runner is not at a completed boundary.");
        }
    }

    /** Domain-separated seed mixer with deliberately wrapping 64-bit arithmetic. */
    static long seedForIsland(long rootSeed, int islandId) {
        long value = (rootSeed ^ 0xD1B54A32D192ED03L) + RNG_INCREMENT * (islandId + 1L);
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static final class Island {
        private final int id;
        private final int size;
        private final StatefulRandom random;
        private final TournamentSelector selection;
        private final Recombination recombination;
        private Population current;
        private Population scratch;
        private long evaluations;
        private Best best;

        private Island(int id, int size, Settings settings, StatefulRandom random, Population current) {
            this.id = id;
            this.size = size;
            this.random = random;
            selection = new TournamentSelector(settings.selectionPressure());
            recombination = new Recombination(random);
            int length = settings.geneLength();
            recombination.configure(CrossoverFactory.create("onepoint", length, random), settings.crossoverRate(),
                    MutationFactory.create(settings.mutationType(), settings.mutationRate(), length, false, random));
            this.current = current;
            scratch = PopulationFactory.create(size, length);
        }

        private Statistics statistics() {
            int minimum = Integer.MAX_VALUE;
            int maximum = Integer.MIN_VALUE;
            long scoreSum = 0;
            for (Individual member : current.getAll()) {
                int score = (int) member.getRawFitness();
                minimum = Math.min(minimum, score);
                maximum = Math.max(maximum, score);
                scoreSum = Math.addExact(scoreSum, score);
            }
            return new Statistics(evaluations, current.size(), minimum, maximum, scoreSum);
        }
    }
}
