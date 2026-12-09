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
 * Verifies that two overlapping real simulator runs in one JVM keep their checkpoints
 * identical to standalone references, regardless of completion order, while the legacy
 * global RNG is deliberately perturbed between completions.
 */
@ResourceLock(Resources.SYSTEM_OUT)
@ResourceLock(Resources.LOCALE)
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
public class MainSimulatorIsolationTest {

    private static final ThreadLocal<RunGate> RUN_GATE = new ThreadLocal<>();
    private static final long TIMEOUT_SECONDS = 10L;
    private static final int GENE_LENGTH = 13;
    private static final int POPULATION_SIZE = 5;

    private static final RunSpec RUN_A = new RunSpec("A", 42L, "onepoint", "bitflip");
    private static final RunSpec RUN_B = new RunSpec("B", 991L, "uniform", "gaussian");

    @TempDir
    Path tempDir;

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

    private static long[] perturbGlobal(long seed) {
        RandomUtils.initialize(seed);
        RandomUtils.nextGaussian();
        RandomUtils.nextDouble();
        return RandomUtils.snapshot();
    }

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

    private CheckpointState readState(Path path) throws Exception {
        return new CheckpointReader().readCheckpointState(path.toString(), GENE_LENGTH, POPULATION_SIZE);
    }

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

    private record RunSpec(String name, long seed, String crossoverType, String mutationType) {
    }

    /**
     * Test-only objective that pauses only the first evaluation of the worker that owns the gate.
     */
    public static class ControlledMaxOnesProblem implements Problem {
        private final MaxOnesProblem delegate = new MaxOnesProblem();

        public ControlledMaxOnesProblem() {
        }

        @Override
        public double evaluate(byte[] gene, int geneLength) {
            RunGate gate = RUN_GATE.get();
            if (gate != null) {
                gate.pauseOnce();
            }
            return delegate.evaluate(gene, geneLength);
        }
    }

    private static final class RunGate {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        private boolean firstEvaluation = true; // Accessed only by its worker.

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
