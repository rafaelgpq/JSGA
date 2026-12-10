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
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end deterministic crowding tests through the packed simulator, using literal seeded boundary and evaluation oracles, observable report invariance, singleton behavior and rejection of unsupported persistence.
 */
class DeterministicCrowdingIntegrationTest {
    /**
     * Shared CLI configuration: four logical bits, seed 73, one-point crossover at probability one and bit flip at 0.25, with unrelated stopping and elitism disabled.
     */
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
    /**
     * Manual four-member population fixture, in the specified order.
     */
    private static final String MANUAL = """
            population.size=4
            initialization.type=manual
            initialization.genes=0000,0110,1110,1000
            """;
    /**
     * Literal initial boundary oracle: four clean members with negative one-count scores and untouched seed-73 generator state.
     */
    private static final Boundary MANUAL_INITIAL = boundary(
            new long[]{73, 0, 0, 0}, slot("0000", 0), slot("0110", -2), slot("1110", -3), slot("1000", -1));
    /**
     * Extracts complete generation and objective-evaluation trace lines from stdout.
     */
    private static final Pattern EVALUATIONS = Pattern.compile("^Gen \\d+, Evaluations \\d+$", Pattern.MULTILINE);

    /**
     * Isolated temporary configuration, checkpoint and report directory.
     */
    @TempDir
    Path directory;

    /**
     * Requires the manual seed-73 transition to preserve the exact slot order, expected genomes and scores, final RNG snapshot with 41 primitive draws, and evaluation totals 4 and 8; checks reported endpoint genomes.
     * @throws IOException if the fixture cannot be written or run
     */
    @Test
    void manualCliTransitionMatchesSeed73Oracle() throws IOException {
        Run run = run(MANUAL + "max.generations=2\n");
        assertThat(run.boundaries()).containsExactly(MANUAL_INITIAL, boundary(
                new long[]{6260705749512347558L, 41, 0, 0},
                slot("0101", -2), slot("0110", -2), slot("1110", -3), slot("1010", -2)));
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 4", "Gen 1, Evaluations 8");
        assertThat(run.output()).contains("[0] 0101  Fitness: -2.00", "[3] 1010  Fitness: -2.00");
    }

    /**
     * Requires a generation cap of one to emit only the initial four evaluated members and a single evaluation trace.
     * @throws IOException if fixture I/O fails
     */
    @Test
    void generationLimitOneReportsOnlyTheEvaluatedInitialPopulation() throws IOException {
        Run run = run(MANUAL + "max.generations=1\n");
        assertThat(run.boundaries()).containsExactly(MANUAL_INITIAL);
        assertThat(run.evaluations()).containsExactly("Gen 0, Evaluations 4");
    }

    /**
     * Requires three literal boundaries for a five-member seeded random population, with evaluation counts 5, 9 and 13; changing reporting and unused selection options must leave boundaries and counts identical. Checks the first five report columns.
     * @throws IOException if fixture or report I/O fails
     */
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

    /**
     * Requires the singleton genome 1010 to remain clean and unchanged over three boundaries, with exactly one evaluation and no RNG advancement.
     * @throws IOException if fixture I/O fails
     */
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

    /**
     * Exercises each unsupported persistence option independently and requires rejection naming the option before any checkpoint or report file is created.
     * @param feature checkpoint or restart
     * @throws IOException if the configuration cannot be written
     */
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

    /**
     * Runs the CLI with a boundary observer that records logical genomes, raw and adjusted scores, dirty flags and RNG words; captures stdout, checks that the global RNG state is unchanged, and emits the captured evidence to the test log.
     * @param options appended configuration overrides
     * @return captured boundaries, evaluation lines and stdout
     * @throws IOException if fixture I/O fails
     */
    private Run run(String options) throws IOException {
        return run(options, Map.of());
    }

    /**
     * Runs the simulator with additional path-valued properties.
     * @param options appended configuration overrides
     * @param paths literal filesystem paths to serialize as Java properties
     * @return captured boundaries, evaluation lines and stdout
     * @throws IOException if fixture I/O fails
     */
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

    /**
     * Writes merged settings and run-specific paths using standard Java properties escaping.
     * @param options appended properties
     * @param paths literal filesystem paths
     * @return configuration path
     * @throws IOException if the file cannot be written
     */
    private Path writeConfig(String options, Map<String, Path> paths) throws IOException {
        Properties properties = new Properties();
        properties.load(new StringReader(SETTINGS + options));
        paths.forEach((key, path) -> properties.setProperty(key, path.toString()));
        Path config = Files.createTempFile(directory, "crowding-", ".properties");
        try (var output = Files.newOutputStream(config)) {
            properties.store(output, null);
        }
        return config;
    }

    /**
     * Creates a clean expected member whose raw and adjusted objective values are equal.
     * @param genome logical bit string
     * @param score expected raw and adjusted objective
     * @return expected slot
     */
    private static Slot slot(String genome, double score) {
        return new Slot(genome, score, score, false);
    }

    /**
     * Constructs an ordered boundary oracle from literal slots and RNG words.
     * @param rng expected generator snapshot
     * @param slots expected members in population order
     * @return expected boundary
     */
    private static Boundary boundary(long[] rng, Slot... slots) {
        return new Boundary(List.of(slots), Arrays.stream(rng).boxed().toList());
    }

    /**
     * Recorded logical genome, raw and adjusted objective scores and dirty-state flag of a member at a boundary.
     * @param genome logical binary genome at the boundary
     * @param rawFitness raw objective value
     * @param fitness adjusted selection fitness
     * @param dirty whether objective evaluation is required
     */
    private record Slot(String genome, double rawFitness, double fitness, boolean dirty) { }
    /**
     * Ordered population slots and generator snapshot recorded at one boundary.
     * @param slots recorded population slots in original order
     * @param rng boxed generator-state values in snapshot order
     */
    private record Boundary(List<Slot> slots, List<Long> rng) { }
    /**
     * Captured boundary records, evaluation trace lines and full CLI output for one run.
     * @param boundaries chronological population and RNG snapshots
     * @param evaluations captured evaluation-count trace lines
     * @param output complete captured CLI output
     */
    private record Run(List<Boundary> boundaries, List<String> evaluations, String output) { }
}
