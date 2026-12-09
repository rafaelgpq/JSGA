package com.rafaelgpq.jsga;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import com.rafaelgpq.jsga.checkpoint.CheckpointReader;
import com.rafaelgpq.jsga.checkpoint.CheckpointState;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.problem.MaxOnesProblem;
import com.rafaelgpq.jsga.problem.Problem;
import com.rafaelgpq.jsga.util.RandomUtils;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concurrency isolation regression for two ordinary packed simulator runs with different seeds and operator choices. Coordinates overlapping evaluations in both completion orders, comparing exact saved state with separate standalone references; does not assert thread safety of arbitrary user objectives.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock(Resources.LOCALE)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
public class MainSimulatorIsolationTest {

    /**
     * Worker-local gate used by the test objective to pause only its own run.
     */
    private static final ThreadLocal<RunGate> RUN_GATE = new ThreadLocal<>();
    /**
     * Maximum wait for each controlled synchronization event, in seconds.
     */
    private static final long TIMEOUT_SECONDS = 10L;
    /**
     * Logical width of the packed test genomes.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Number of candidates per run.
     */
    private static final int POPULATION_SIZE = 5;

    /**
     * Seed 42 fixture using one-point crossover and bit-flip mutation.
     */
    private static final RunSpec RUN_A = new RunSpec("A", 42L, "onepoint", "bitflip");
    /**
     * Seed 991 fixture using uniform crossover and Gaussian mutation.
     */
    private static final RunSpec RUN_B = new RunSpec("B", 991L, "uniform", "gaussian");

    /**
     * JUnit-managed directory containing independent configuration and checkpoint files.
     */
    @TempDir
    Path tempDir;

    /**
     * Captures console output and fixes locale, obtains two standalone reference checkpoints, then overlaps both runs in both completion orders. Restores global RNG state, locale and output in finally.
     * @throws Exception for fixture, synchronization or execution failure
     */
    @Test
    void overlappingRunsMatchStandaloneReferencesInBothCompletionOrders() throws Exception {
        PrintStream originalOut = System.out;
        Locale originalLocale = Locale.getDefault();
        long[] originalGlobal = RandomUtils.snapshot();
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(sink, true, StandardCharsets.UTF_8)) {
            Locale.setDefault(Locale.US);
            System.setOut(capture);

            Map<String, CheckpointState> references = new LinkedHashMap<>();
            references.put(RUN_A.name(), runStandalone(RUN_A, 7001L));
            references.put(RUN_B.name(), runStandalone(RUN_B, 7002L));
            assertThat(references.get(RUN_A.name()).getRandomState())
                    .isNotEqualTo(references.get(RUN_B.name()).getRandomState());

            runControlledOrder("first-A", RUN_A, RUN_B, references);
            runControlledOrder("first-B", RUN_B, RUN_A, references);
        } finally {
            System.setOut(originalOut);
            Locale.setDefault(originalLocale);
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Executes one simulator invocation after perturbing the global stream, verifies that stream is unchanged and returns the generation-three checkpoint with positive evaluation and random-draw counts.
     * @param spec run configuration
     * @param perturbationSeed unrelated global seed
     * @return standalone checkpoint
     * @throws Exception for setup or execution failure
     */
    private CheckpointState runStandalone(RunSpec spec, long perturbationSeed) throws Exception {
        Path checkpoint = tempDir.resolve("reference-" + spec.name() + ".chk");
        Path config = writeConfig(spec, checkpoint, "reference-" + spec.name());
        long[] before = perturbGlobal(perturbationSeed);

        MainSimulator.main(new String[]{config.toString()});

        assertThat(RandomUtils.snapshot()).containsExactly(before);
        CheckpointState state = readState(checkpoint);
        assertThat(state.getGeneration()).isEqualTo(3);
        assertThat(state.getEvaluationCount()).isPositive();
        assertThat(state.getRandomState()[1]).isPositive();
        return state;
    }

    /**
     * Starts two workers, waits for both objectives to reach their per-thread gates, releases them in the requested order and compares both resulting checkpoints with standalone references. Uses bounded waits and cleans up the executor.
     * @param label unique file prefix
     * @param first first run to release
     * @param second second run to release
     * @param references standalone reference states
     * @throws Exception for execution or synchronization failure
     */
    private void runControlledOrder(String label, RunSpec first, RunSpec second,
                                    Map<String, CheckpointState> references) throws Exception {
        RunGate firstGate = new RunGate();
        RunGate secondGate = new RunGate();
        Path firstCheckpoint = tempDir.resolve(label + "-" + first.name() + ".chk");
        Path secondCheckpoint = tempDir.resolve(label + "-" + second.name() + ".chk");
        Path firstConfig = writeConfig(first, firstCheckpoint, label + "-" + first.name());
        Path secondConfig = writeConfig(second, secondCheckpoint, label + "-" + second.name());
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Void> firstFuture = executor.submit(worker(firstConfig, firstGate));
            assertThat(firstGate.entered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();
            Future<Void> secondFuture = executor.submit(worker(secondConfig, secondGate));
            assertThat(secondGate.entered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();

            long[] perturbedBeforeFirst = perturbGlobal(8001L);
            firstGate.release.countDown();
            firstFuture.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            assertThat(secondFuture.isDone()).isFalse();
            assertThat(RandomUtils.snapshot()).containsExactly(perturbedBeforeFirst);

            long[] perturbedBeforeSecond = perturbGlobal(8002L);
            secondGate.release.countDown();
            secondFuture.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            assertThat(RandomUtils.snapshot()).containsExactly(perturbedBeforeSecond);
        } finally {
            firstGate.release.countDown();
            secondGate.release.countDown();
            executor.shutdownNow();
            if (!executor.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Executor did not terminate for order " + label + ".");
            }
        }

        assertSameCheckpoint(references.get(first.name()), readState(firstCheckpoint));
        assertSameCheckpoint(references.get(second.name()), readState(secondCheckpoint));
    }

    /**
     * Creates a callable installing the worker-local gate before invoking the simulator and removing it in finally.
     * @param config run configuration file
     * @param gate worker-local pause gate
     * @return task for an executor
     */
    private static Callable<Void> worker(Path config, RunGate gate) {
        return () -> {
            RUN_GATE.set(gate);
            try {
                MainSimulator.main(new String[]{config.toString()});
                return null;
            } finally {
                RUN_GATE.remove();
            }
        };
    }

    /**
     * Reseeds the legacy global RNG and consumes one Gaussian and one uniform draw, returning the resulting unrelated state.
     * @param seed perturbation seed
     * @return global RNG snapshot
     */
    private static long[] perturbGlobal(long seed) {
        RandomUtils.initialize(seed);
        RandomUtils.nextGaussian();
        RandomUtils.nextDouble();
        return RandomUtils.snapshot();
    }

    /**
     * Compares generation, evaluation count, RNG words and every population slot's logical width, packed bytes, adjusted/raw fitness and dirty flag.
     * @param expected reference checkpoint
     * @param actual overlapping run checkpoint
     */
    private static void assertSameCheckpoint(CheckpointState expected, CheckpointState actual) {
        assertThat(actual.getGeneration()).isEqualTo(expected.getGeneration());
        assertThat(actual.getEvaluationCount()).isEqualTo(expected.getEvaluationCount());
        assertThat(actual.getRandomState()).containsExactly(expected.getRandomState());
        assertThat(actual.getPopulation().size()).isEqualTo(expected.getPopulation().size());
        for (int i = 0; i < expected.getPopulation().size(); i++) {
            Individual e = expected.getPopulation().get(i);
            Individual a = actual.getPopulation().get(i);
            assertThat(a.getGeneLength()).isEqualTo(e.getGeneLength());
            assertThat(a.getGene()).isEqualTo(e.getGene());
            assertThat(a.getFitness()).isEqualTo(e.getFitness());
            assertThat(a.getRawFitness()).isEqualTo(e.getRawFitness());
            assertThat(a.needsEvaluation()).isEqualTo(e.needsEvaluation());
        }
    }

    /**
     * Reads the saved state with the fixed fixture width and population size.
     * @param path checkpoint file
     * @return deserialized state
     * @throws Exception for file or parse failure
     */
    private CheckpointState readState(Path path) throws Exception {
        return new CheckpointReader().readCheckpointState(path.toString(), GENE_LENGTH, POPULATION_SIZE);
    }

    /**
     * Writes an independent four-generation configuration with the selected seed and variation operators and requested checkpoint destination.
     * @param spec selected run settings
     * @param checkpoint output checkpoint
     * @param name unique fixture file stem
     * @return configuration path
     * @throws Exception for file failure
     */
    private Path writeConfig(RunSpec spec, Path checkpoint, String name) throws Exception {
        Properties properties = new Properties();
        properties.setProperty("population.size", Integer.toString(POPULATION_SIZE));
        properties.setProperty("gene.length", Integer.toString(GENE_LENGTH));
        properties.setProperty("max.generations", "4");
        properties.setProperty("seed", Long.toString(spec.seed()));
        properties.setProperty("problem", ControlledMaxOnesProblem.class.getName());
        properties.setProperty("initialization.type", "random");
        properties.setProperty("selection.type", "rank");
        properties.setProperty("selection.parameter", "0.2");
        properties.setProperty("gap.size", "0.6");
        properties.setProperty("crossover.type", spec.crossoverType());
        properties.setProperty("crossover.rate", "1");
        properties.setProperty("mutation.type", spec.mutationType());
        properties.setProperty("mutation.rate", "0.2");
        properties.setProperty("mutation.adaptive", "false");
        properties.setProperty("diversity.enabled", "true");
        properties.setProperty("diversity.strategy", "random_immigrants");
        properties.setProperty("random_immigrants.count", "1");
        properties.setProperty("checkpoint.enabled", "true");
        properties.setProperty("checkpoint.file", checkpoint.toString());
        properties.setProperty("checkpoint.interval", "1");
        properties.setProperty("elitism.enabled", "false");
        properties.setProperty("convergence.enabled", "false");
        properties.setProperty("termination.done.enabled", "false");
        properties.setProperty("dpe.enabled", "false");
        properties.setProperty("report.enabled", "false");
        properties.setProperty("schema.enabled", "false");

        Path config = tempDir.resolve("config-" + name + ".properties");
        try (OutputStream output = Files.newOutputStream(config)) {
            properties.store(output, null);
        }
        return config;
    }

    /**
     * Immutable run identity, seed, crossover type and mutation type used to construct isolated simulator configurations.
     * @param name test run identifier used for isolated paths
     * @param seed seed configured for the run
     * @param crossoverType configured crossover operator name
     * @param mutationType configured mutation operator name
     */
    private record RunSpec(String name, long seed, String crossoverType, String mutationType) {
    }

    /**
     * Reflectively instantiable test objective that pauses on the first evaluation per worker before delegating to MaxOnes.
     */
    public static class ControlledMaxOnesProblem implements Problem {
        /**
         * Ordinary objective delegate; the gate does not alter its returned score.
         */
        private final MaxOnesProblem delegate = new MaxOnesProblem();

        /**
         * Public no-argument constructor required by the simulator's reflective objective loader.
         */
        public ControlledMaxOnesProblem() {
        }

        /**
         * Pauses once if the current thread has an installed gate, then evaluates the packed genome.
         * @param gene packed candidate
         * @param geneLength logical width
         * @return delegated objective value
         */
        @Override
        public double evaluate(byte[] gene, int geneLength) {
            RunGate gate = RUN_GATE.get();
            if (gate != null) {
                gate.pauseOnce();
            }
            return delegate.evaluate(gene, geneLength);
        }
    }

    /**
     * Two-latch synchronization fixture accessed by its owning worker and the controlling test thread.
     */
    private static final class RunGate {
        /**
         * Signals that the first evaluation has reached the pause point.
         */
        final CountDownLatch entered = new CountDownLatch(1);
        /**
         * Signals that the controller permits execution to resume.
         */
        final CountDownLatch release = new CountDownLatch(1);
        /**
         * Worker-owned flag distinguishing the first evaluation from subsequent calls.
         */
        private boolean firstEvaluation = true; // Accessed only by its worker.

        /**
         * Signals entry and awaits release on the first invocation only. A timeout or interruption becomes an IllegalStateException; interruption status is restored.
         */
        void pauseOnce() {
            if (!firstEvaluation) {
                return;
            }
            firstEvaluation = false;
            entered.countDown();
            try {
                if (!release.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting for run release.");
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Run interrupted while paused.", exception);
            }
        }
    }
}
