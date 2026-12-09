# Runnable replacement-policy examples

## Choose mating and survival separately

Parent selection chooses mating inputs; replacement chooses survivors from evaluated slots. Existing `solve` overloads retain one-elite generational replacement. Use `solveWithReplacement` to opt into a different replacement policy, and pass an observer as its final argument only when snapshots are wanted. All collaborators operate in the accepted single-run RNG ownership model.

| Setting | Children per admitted cycle M | Survivor rule | Direct evaluations after G completed cycles |
| --- | --- | --- | --- |
| `new GenerationalReplacement<>(0)` | N | All children, in supplied order | N + G*N |
| `new GenerationalReplacement<>()` or `(1)` | N-1 | First best parent, then all children | N + G*(N-1) |
| `new GenerationalReplacement<>(2)` | N-2, requires N>2 | Best two parent slots in stable order, then all children | N + G*(N-2) |
| `new SteadyStateReplacement<>()` | 1 | Replace first worst parent only for a strictly better child | N + G |

All parent populations require N>=2; generational E must satisfy 0<=E<N. Policies use cached scores and make no objective calls or RNG draws. Wrappers and immutable solutions retain their identities, while list structures are unmodifiable. Signed-zero ties follow strict objective comparisons. Steady-state rejection still consumes the child's direct evaluation and completes one cycle; it does not refund work or trigger stagnation stopping.

## Complete TSP example

Save this block as `ReplacementPoliciesExample.java` in an external directory. It uses the public JAR, a fixed rectangle, seed 73, population N=8, maxGenerations=100 and cap=22. TSP local search is explicitly NONE; TSP has no solved shortcut. Each run starts with a fresh seeded stream. The explicit observer stores history only because this example asks for it; the library does not store default history.

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import com.rafaelgpq.jsga.representation.Permutation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ReplacementPoliciesExample {
    public static void main(String[] args) {
        run("GEN/E0", new GenerationalReplacement<>(0));
        run("GEN/E1", new GenerationalReplacement<>(1));
        run("GEN/E2", new GenerationalReplacement<>(2));
        run("STEADY", new SteadyStateReplacement<>());
    }

    private static void run(String label, ReplacementPolicy<Permutation> replacement) {
        var cities = List.of(new TspProblem.City(0, 0), new TspProblem.City(4, 0),
                new TspProblem.City(4, 3), new TspProblem.City(0, 3));
        // NONE keeps local-search distance work outside this accounting example.
        var problem = new PermutationTspProblem(cities, TspProblem.LocalSearch.NONE);
        var config = new OptimizationConfig(8, 100, 3, 1.0, 0.25, 73L, 22L);
        List<ObjectiveStatistics> history = new ArrayList<>();
        var result = new GeneticAlgorithm().solveWithReplacement(problem, config,
                problem::crossover, problem::mutate, new TournamentParentSelection(3),
                replacement, history::add);
        if (history.size() != result.getGenerations() + 1) {
            throw new AssertionError("Expected initialization plus one snapshot per completed cycle");
        }
        System.out.printf(Locale.US,
                "%s distance=%.6f generations=%d evaluations=%d snapshots=%d reason=%s%n",
                label, result.getBestFitness(), result.getGenerations(), result.getEvaluations(),
                history.size(), result.getTerminationReason());
    }
}
```

Expected output for this exact fixture and seed:

```text
GEN/E0 distance=14.000000 generations=1 evaluations=16 snapshots=2 reason=EVALUATION_BUDGET
GEN/E1 distance=14.000000 generations=2 evaluations=22 snapshots=3 reason=EVALUATION_BUDGET
GEN/E2 distance=14.000000 generations=2 evaluations=20 snapshots=3 reason=EVALUATION_BUDGET
STEADY distance=14.000000 generations=14 evaluations=22 snapshots=15 reason=EVALUATION_BUDGET
```

| Setting | Initial evaluations | Children per cycle | Completed cycles | Final direct evaluations | Unused cap | Snapshots |
| --- | --- | --- | --- | --- | --- | --- |
| GEN/E0 | 8 | 8 | 1 | 16 | 6 | 2 |
| GEN/E1 | 8 | 7 | 2 | 22 | 0 | 3 |
| GEN/E2 | 8 | 6 | 2 | 20 | 2 | 3 |
| STEADY | 8 | 1 | 14 | 22 | 0 | 15 |

The runner admits whole planned batches, so a remainder can be unusable. A rejected steady-state child still appears in its direct-work ledger. Equal cycle counts are not equal work; the same cap may also yield different actual direct evaluations. The repeated distance 14 on this easy rectangle does not establish convergence, operator equivalence, equal work, a speedup or comparative performance. Use direct calls, hidden local-search work and measured time separately in any later benchmark.

`OptimizationResult` retains the best directly evaluated candidate ever seen. Observer statistics describe the current survivor population. With no elites or a custom policy, the population can lose that incumbent; it is not automatically injected into survivors. All direct children participate in the solved check after replacement and observation, even if discarded. A successful run emits G+1 snapshots. Full initialization still occurs for a zero generation limit or initially solved problem. At completed boundaries, solved takes precedence, then generation limit, then admission of a further batch. See [EVOLUTION_POLICIES.md](EVOLUTION_POLICIES.md), [EVALUATION_ACCOUNTING.md](EVALUATION_ACCOUNTING.md) and [STATISTICS_SEMANTICS.md](STATISTICS_SEMANTICS.md).

## Compile and run against the JAR

From the repository root, build once with the configured `bash ./mvnw clean verify`. Set EXAMPLE_DIR to the external folder containing the exact Java block. The following commands use the macOS/Linux classpath separator; use `;` on Windows.

```bash
JSGA_JAR="$(pwd)/target/jsga-1.0-SNAPSHOT.jar"
mkdir -p "$EXAMPLE_DIR/classes"
javac --release 17 -cp "$JSGA_JAR" -d "$EXAMPLE_DIR/classes" "$EXAMPLE_DIR/ReplacementPoliciesExample.java"
java -Duser.language=en -Duser.country=US -cp "$EXAMPLE_DIR/classes:$JSGA_JAR" ReplacementPoliciesExample
java -Duser.language=de -Duser.country=DE -cp "$EXAMPLE_DIR/classes:$JSGA_JAR" ReplacementPoliciesExample
```

The example formats with Locale.US without changing the process default locale. Output is identical in these regression environments. `--release 17` and class-file major 61 verify the compile/API target, not a Java 17 runtime certification. Runtime/release matrix work remains Phase 10.

## Phase 7 gate boundary

P7-D compiles this block and both unchanged [permutation-guide examples](PERMUTATION_GUIDE.md) against only the freshly built JAR, then checks their exact output in repeated English/US and German/DE JVMs. A separate external `Phase7ConsumerCheck` validates cached-slot survivor rules, MIN/MAX, no replacement RNG draws, planned counts and budget remainders, rejected-child accounting, best-ever versus population snapshots, solved/admission boundaries, all four prepared selectors, and TSP/N-Queens/VRP/continuous observed/unobserved replay. It also compares legacy solves with explicit one-elite replacement.

That consumer is evidence tooling, not a new production API or repository test class. Extra objective evaluation used by the consumer to validate the returned score is explicitly outside the measured run; it is not an extra runner evaluation. Existing JUnit tests and binary/golden/replay regressions remain the configured verification basis. Gate evidence records actual commands, outputs, versions, XML and JAR/source hashes. No old evidence directory is required to run this gate.

Phase 7 covers these particular JSGA evolution policies. It adds no generic checkpointing, new representation family, diversity/islands, original-C parity, full GAlib integration, engine unification, release certification or performance claim. Phase 7 remains pending reviewer acceptance of its final gate.
