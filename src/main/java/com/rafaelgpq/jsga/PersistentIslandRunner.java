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
 * Sequential persistent independent-island engine restricted to packed MaxOnes minimization. Each island owns its population, scratch buffer and random stream. Completed boundaries follow local evolution and any due simultaneous ring migration. Historical best records track direct evaluations rather than imported candidates; the aggregate best is the minimum across island histories. This is not parallel execution or transient partitioning.
 */
final class PersistentIslandRunner {

    /**
     * Immutable configuration of the supported evolutionary policy and partition dimensions.
     * @param populationSize total number of individuals across all islands
     * @param geneLength logical packed genome width
     * @param islandCount number of nonempty independent partitions
     * @param rootSeed root of deterministic per-island seeds
     * @param migrationInterval positive number of completed epochs between migrations
     * @param migrationSize requested migrants per directed ring edge; clipped by local capacities
     * @param selectionPressure packed tournament parameter in (0, 1]
     * @param crossoverRate one-point crossover probability
     * @param mutationType bitflip or gaussian
     * @param mutationRate operator-specific mutation probability
     */
    record Settings(int populationSize, int geneLength, int islandCount, long rootSeed,
                    int migrationInterval, int migrationSize, double selectionPressure,
                    double crossoverRate, String mutationType, double mutationRate) {
        /**
         * Validates nonempty partitions, logical genome length, migration interval and size, selection pressure, operator probabilities and supported mutation name.
         * @param populationSize total number of individuals across all islands
         * @param geneLength logical packed genome width
         * @param islandCount number of nonempty independent partitions
         * @param rootSeed root of deterministic per-island seeds
         * @param migrationInterval positive number of completed epochs between migrations
         * @param migrationSize requested migrants per directed ring edge; clipped by local capacities
         * @param selectionPressure packed tournament parameter in (0, 1]
         * @param crossoverRate one-point crossover probability
         * @param mutationType bitflip or gaussian
         * @param mutationRate operator-specific mutation probability
         * @throws IllegalArgumentException for unsupported dimensions or policy
         */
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

        /**
         * Distributes the population as evenly as possible, assigning one extra slot to each of the first remainder islands. Caller supplies a valid zero-based island ID.
         * @param id island index
         * @return fixed local population size
         */
        int islandSize(int id) {
            return populationSize / islandCount + (id < populationSize % islandCount ? 1 : 0);
        }
    }

    /**
     * Immutable record of an island's earliest directly evaluated candidate at its best raw score; imported migrants do not create discovery records.
     * @param islandId discovery island
     * @param epoch discovery epoch (zero for initialization)
     * @param slot discovery slot, not necessarily its current location
     * @param rawScore integer negative one-bit count
     * @param genome logical binary genome at discovery
     */
    record Best(int islandId, int epoch, int slot, int rawScore, String genome) {
    }

    /**
     * Current-survivor summary plus accumulated local objective evaluation count. Integer score sum permits a size-weighted aggregate mean.
     * @param evaluations cumulative actual evaluations
     * @param size number of current survivors
     * @param minimum smallest current raw objective
     * @param maximum largest current raw objective
     * @param scoreSum exact sum of survivor scores
     */
    record Statistics(long evaluations, int size, int minimum, int maximum, long scoreSum) {
        /**
         * Divides the integer score sum by the nonempty survivor count using floating-point arithmetic.
         * @return arithmetic mean of current raw objectives
         */
        double mean() {
            return (double) scoreSum / size;
        }
    }

    /**
     * Detached boundary snapshot of one island. The runner copies population and RNG state before constructing this record; the record itself does not defensively copy its mutable components.
     * @param id island index
     * @param population detached current survivors
     * @param randomState detached four-long RNG snapshot
     * @param best immutable local discovery record
     * @param statistics current survivor summary and cumulative evaluation count
     */
    record IslandSnapshot(int id, Population population, long[] randomState, Best best, Statistics statistics) {
    }

    /**
     * Completed epoch snapshot with ordered island copies, aggregate statistics and best directly evaluated candidate. The list created by snapshot is unmodifiable, but its population and array components remain mutable.
     * @param completedEpoch completed epoch, zero for initialized state
     * @param islands snapshots in ascending island order
     * @param best aggregate historical best
     * @param statistics size-weighted aggregate and total evaluation count
     */
    record Boundary(int completedEpoch, List<IslandSnapshot> islands, Best best, Statistics statistics) {
    }

    /**
     * Decoded island state passed from checkpoint validation to the runner, whose restore path copies the population and reconstructs RNG state. This record itself does not copy arrays or population.
     * @param population decoded clean population
     * @param randomState decoded RNG snapshot
     * @param evaluations cumulative local objective evaluations
     * @param best local historical discovery record
     */
    record RestoredIsland(Population population, long[] randomState, long evaluations, Best best) {
    }

    /**
     * Additive step of the underlying stateful random stream, also used to derive island seeds and validate stored draw counts with long wraparound.
     */
    static final long RNG_INCREMENT = 0x9E3779B97F4A7C15L;
    /**
     * Orders historical best candidates by increasing raw score, then earliest epoch, lowest island ID and lowest discovery slot.
     */
    private static final Comparator<Best> BEST_ORDER = Comparator.comparingInt(Best::rawScore)
            .thenComparingInt(Best::epoch)
            .thenComparingInt(Best::islandId)
            .thenComparingInt(Best::slot);

    /**
     * Immutable island policy and dimensions retained for the run.
     */
    private final Settings settings;
    /**
     * Shared stateless objective evaluation service for packed MaxOnes; counts are accumulated per island.
     */
    private final FitnessEvaluator evaluator;
    /**
     * Ordered private list of independent island state objects.
     */
    private final List<Island> islands;
    /**
     * Most recent successfully completed epoch; zero after initialization.
     */
    private int completedEpoch;
    /**
     * True only when all local evolution, migration and boundary validation have completed; failed advance does not expose a new valid boundary.
     */
    private boolean atBoundary;

    /**
     * Creates independent seeded populations using random initialization, evaluates them and exposes epoch zero.
     * @param settings validated policy
     * @return initialized boundary runner
     */
    static PersistentIslandRunner random(Settings settings) {
        return new PersistentIslandRunner(settings, null, 0, null);
    }

    /**
     * Validates exactly one binary genome of configured width per global slot and distributes them in contiguous island order. Initialization does not draw random genomes.
     * @param settings validated policy
     * @param genes ordered manual genomes
     * @return evaluated epoch-zero runner
     * @throws IllegalArgumentException for invalid manual genomes
     */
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

    /**
     * Restores previously decoded island states without fresh initialization or evaluation. The checkpoint codec must validate consistency before calling this method.
     * @param settings matching policy
     * @param epoch restored completed epoch
     * @param decoded island states in ID order
     * @return restored boundary runner
     */
    static PersistentIslandRunner restore(Settings settings, int epoch, List<RestoredIsland> decoded) {
        return new PersistentIslandRunner(settings, null, epoch, decoded);
    }

    /**
     * Constructs local populations and RNG streams or copies the decoded populations and restores each stream. Allocates fresh scratch buffers; for new runs evaluates each initialized population and records first minima. Validates the initial boundary before setting its epoch.
     * @param settings matching island policy
     * @param genes optional global manual genome list; null means random when not restoring
     * @param epoch initial or restored epoch
     * @param decoded optional validated states in ID order
     */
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

    /**
     * Advances from a valid boundary to an absolute target epoch. Fresh runs can emit epoch zero; restarts do not duplicate the initial trace. Writes due interval and final checkpoints, then prints aggregate completion. No early fitness termination is applied.
     * @param targetEpoch target completed epoch not below current
     * @param fresh whether to emit initial trace and checkpoint as a new run
     * @param trace enable boundary trace records
     * @param checkpointInterval positive interval when output is enabled
     * @param output optional validated checkpoint destination
     * @throws IOException for checkpoint failure
     * @throws IllegalArgumentException for a target before current epoch
     */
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

    /**
     * Writes the boundary if due, then prints per-island and aggregate traces if enabled. Does not advance evolutionary state.
     * @param boundary completed detached snapshot
     * @param trace whether to print
     * @param checkpointDue whether to write
     * @param output destination required when checkpointDue is true
     * @throws IOException for checkpoint write failure
     */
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

    /**
     * Prints a root-locale line containing survivor statistics, cumulative evaluations and historical discovery provenance.
     * @param label record label
     * @param epoch completed epoch
     * @param scope island or aggregate identifier
     * @param stats survivor summary
     * @param best best-ever directly evaluated record
     */
    private static void print(String label, int epoch, String scope, Statistics stats, Best best) {
        System.out.printf(Locale.ROOT,
                "%s epoch=%d %s size=%d evaluations=%d min=%d max=%d mean=%s "
                        + "best=%s score=%d foundEpoch=%d foundIsland=%d foundSlot=%d%n",
                label, epoch, scope, stats.size(), stats.evaluations(), stats.minimum(), stats.maximum(), stats.mean(),
                best.genome(), best.rawScore(), best.epoch(), best.islandId(), best.slot());
    }

    /**
     * Performs one sequential local selection, recombination and selective evaluation for every island, swaps current and scratch buffers, then performs due ring migration. Validates the new boundary before publishing its epoch. A failure after starting leaves the runner outside a completed boundary; no rollback is attempted.
     */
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

    /**
     * Records dirty slots before selective evaluation and increments the island count by the evaluator's actual returned count. Updates history only for newly evaluated candidates with strictly better raw scores; equal scores retain earlier discovery.
     * @param island owning state
     * @param population population to evaluate
     * @param epoch discovery epoch
     */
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

    /**
     * Requires a completed boundary and copies every current population and random snapshot. Combines exact counts and score sums, minimum and maximum survivor scores, and the deterministic historical best.
     * @return detached snapshot with ordered unmodifiable island list
     * @throws IllegalStateException outside a completed boundary
     */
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
     * Simultaneously migrates cloned best raw-score members clockwise. Snapshots all outgoing candidates and worst destination slots before any replacements; stable sorting resolves ties by original order. Each edge transfers at most the source and destination capacities. Migration neither evaluates nor consumes RNG draws.
     * @param populations current island populations in ring order
     * @param migrationSize requested number per edge, zero disables migration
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

    /**
     * Checks current and scratch sizes, nonnegative RNG draws, genome shape and zero padding, clean state and equality of finite integral raw and stored scores in the legal MaxOnes range. Does not independently recompute every objective here; the checkpoint codec does.
     * @throws IllegalStateException for invalid boundary state
     */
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

    /**
     * Rejects access while evolution has not completed a validated boundary.
     * @throws IllegalStateException when outside a completed boundary
     */
    private void requireBoundary() {
        if (!atBoundary) {
            throw new IllegalStateException("The island runner is not at a completed boundary.");
        }
    }

    /**
     * Derives a deterministic stream seed using root XOR, additive island offset and a 64-bit mixing sequence. Java long overflow is intentional; this is reproducible stream derivation, not a proof of statistical independence.
     * @param rootSeed configured root seed
     * @param islandId zero-based island ID
     * @return derived seed
     */
    static long seedForIsland(long rootSeed, int islandId) {
        long value = (rootSeed ^ 0xD1B54A32D192ED03L) + RNG_INCREMENT * (islandId + 1L);
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    /**
     * Private mutable state of one island, with its own population buffers and random stream; all evolution occurs on the caller thread.
     */
    private static final class Island {
        /**
         * Fixed zero-based island ID.
         */
        private final int id;
        /**
         * Fixed number of population slots.
         */
        private final int size;
        /**
         * Island-owned random stream including Gaussian cache and draw count.
         */
        private final StatefulRandom random;
        /**
         * Local packed tournament selection policy.
         */
        private final TournamentSelector selection;
        /**
         * Local one-point crossover and configured mutation machinery sharing the island stream.
         */
        private final Recombination recombination;
        /**
         * Current evaluated survivors at completed boundaries.
         */
        private Population current;
        /**
         * Reusable next-generation buffer; swapped with current after local evolution.
         */
        private Population scratch;
        /**
         * Cumulative direct objective evaluations, excluding migration copies.
         */
        private long evaluations;
        /**
         * Earliest directly evaluated candidate attaining the island's best raw score.
         */
        private Best best;

        /**
         * Initializes local selection and recombination against the island's stream and allocates a scratch population; does not evaluate the supplied population.
         * @param id island index
         * @param size local size
         * @param settings shared immutable policy
         * @param random island-owned stream
         * @param current initial or restored current population
         */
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

        /**
         * Computes exact integer sum, minimum and maximum from current raw objectives and includes the accumulated evaluation count.
         * @return current survivor statistics
         */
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
