package com.rafaelgpq.jsga;

import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeterministicCrowdingIntegrationTest {
    private static final String SETTINGS = """
            diversity.enabled=true
            diversity.strategy=deterministic_crowding
            gene.length=4
            seed=73
            gap.size=1
            crossover.type=onepoint
            crossover.rate=1
            mutation.type=bitflip
            mutation.rate=0.25
            elitism.enabled=false
            convergence.enabled=false
            termination.done.enabled=false
            trace=true
            """;
    private static final String MANUAL = """
            population.size=4
            initialization.type=manual
            initialization.genes=0000,0110,1110,1000
            """;
    private static final Boundary MANUAL_INITIAL = boundary(
            new long[]{73, 0, 0, 0}, slot("0000", 0), slot("0110", -2), slot("1110", -3), slot("1000", -1));
    private static final Pattern EVALUATIONS = Pattern.compile("^Gen \\d+, Evaluations \\d+$", Pattern.MULTILINE);

    @TempDir
    Path directory;

    /** Seed-73 parents require no initialization draws. The first transition evaluates four children. */
    @Test
    void manualCliTransitionMatchesSeed73Oracle() throws IOException {
        Run run = run(MANUAL + "max.generations=2\n");
        assertThat(run.boundaries()).containsExactly(MANUAL_INITIAL, boundary(
                new long[]{6260705749512347558L, 41, 0, 0},
                slot("0101", -2), slot("0110", -2), slot("1110", -3), slot("1010", -2)));
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 4", "Gen 1, Evaluations 8");
        assertThat(run.output()).contains("[0] 0101  Fitness: -2.00", "[3] 1010  Fitness: -2.00");
    }

    @Test
    void generationLimitOneReportsOnlyTheEvaluatedInitialPopulation() throws IOException {
        Run run = run(MANUAL + "max.generations=1\n");
        assertThat(run.boundaries()).containsExactly(MANUAL_INITIAL);
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 4");
    }

    /** Five random genomes consume five draws. Slots 0 and 1 sit out successive transitions. */
    @Test
    void oddRandomPopulationMatchesIndependentTraceAndReportingLeavesItUnchanged() throws IOException {
        String options = "population.size=5\nmax.generations=3\n";
        Run run = run(options);
        assertThat(run.boundaries()).containsExactly(
                boundary(new long[]{1663341875487337650L, 5, 0, 0},
                        slot("0001", -1), slot("0101", -2), slot("0011", -2), slot("0001", -1), slot("1000", -1)),
                boundary(new long[]{878018370613332004L, 47, 0, 0},
                        slot("0001", -1), slot("0101", -2), slot("0011", -2), slot("0001", -1), slot("1101", -3)),
                boundary(new long[]{92694865739326358L, 89, 0, 0},
                        slot("1001", -2), slot("0101", -2), slot("0011", -2), slot("0001", -1), slot("1101", -3)));
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 5", "Gen 1, Evaluations 9",
                "Gen 2, Evaluations 13");

        Path report = directory.resolve("report.tsv");
        Run repeated = run(options + "report.enabled=true\n"
                + "selection.type=sus\nselection.parameter=0.25\n", Map.of("report.file", report));
        assertThat(repeated.boundaries()).isEqualTo(run.boundaries());
        assertThat(repeated.evaluations()).isEqualTo(run.evaluations());
        assertThat(Files.readAllLines(report).stream().map(line -> line.split(" ", 6)).map(columns ->
                String.join(" ", Arrays.copyOf(columns, 5))).toList())
                .containsExactly("0 5 0 0 0.00000", "1 9 0 0 0.00000", "2 13 0 0 0.00000");
    }

    @Test
    void singletonNeverVariesOrConsumesDraws() throws IOException {
        Run run = run("""
                population.size=1
                initialization.type=manual
                initialization.genes=1010
                max.generations=3
                """);
        Boundary initial = boundary(new long[]{73, 0, 0, 0}, slot("1010", -2));
        assertThat(run.boundaries()).containsExactly(initial, initial, initial);
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 1", "Gen 1, Evaluations 1",
                "Gen 2, Evaluations 1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"checkpoint", "restart"})
    void rejectsPersistenceBeforeReadingOrCreatingRunFiles(String feature) throws IOException {
        Path checkpoint = directory.resolve("checkpoint.txt");
        Path report = directory.resolve("report.tsv");
        Path config = writeConfig(MANUAL + feature + ".enabled=true\nreport.enabled=true\n",
                Map.of(feature + ".file", checkpoint, "report.file", report));
        assertThatThrownBy(() -> MainSimulator.main(new String[]{config.toString()}))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(feature + ".enabled");
        assertThat(checkpoint).doesNotExist();
        assertThat(report).doesNotExist();
    }

    private Run run(String options) throws IOException {
        return run(options, Map.of());
    }

    private Run run(String options, Map<String, Path> paths) throws IOException {
        Path config = writeConfig(options, paths);
        var boundaries = new ArrayList<Boundary>();
        var output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        long[] globalState = RandomUtils.snapshot();
        try (var capture = new PrintStream(output, false, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            MainSimulator.main(new String[]{config.toString()}, (population, rng) -> {
                List<Slot> slots = population.getAll().stream()
                        .map(individual -> new Slot(DebugUtils.toBinaryString(individual.getGene(),
                                individual.getGeneLength()), individual.getRawFitness(), individual.getFitness(),
                                individual.needsEvaluation()))
                        .toList();
                Boundary observed = new Boundary(slots, Arrays.stream(rng).boxed().toList());
                boundaries.add(observed);
            });
        } finally {
            System.setOut(previous);
        }
        assertThat(RandomUtils.snapshot()).containsExactly(globalState);
        String stdout = output.toString(StandardCharsets.UTF_8);
        List<String> evaluations = EVALUATIONS.matcher(stdout).results().map(match -> match.group()).toList();
        // Keep the actual captured boundary and accounting evidence in Surefire XML.
        System.out.println("CROWDING_BOUNDARIES " + boundaries);
        System.out.println("CROWDING_EVALUATIONS " + evaluations);
        return new Run(boundaries, evaluations, stdout);
    }

    private Path writeConfig(String options, Map<String, Path> paths) throws IOException {
        return TestPropertyFiles.write(Files.createTempFile(directory, "crowding-", ".properties"), SETTINGS + options, paths);
    }

    private static Slot slot(String genome, double score) {
        return new Slot(genome, score, score, false);
    }

    private static Boundary boundary(long[] rng, Slot... slots) {
        return new Boundary(List.of(slots), Arrays.stream(rng).boxed().toList());
    }

    private record Slot(String genome, double rawFitness, double fitness, boolean dirty) { }
    private record Boundary(List<Slot> slots, List<Long> rng) { }
    private record Run(List<Boundary> boundaries, List<String> evaluations, String output) { }
}
