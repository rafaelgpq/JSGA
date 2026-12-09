# Permutation Guide

This guide covers JSGA's typed permutation values, the PMX, OX, and swap operators, and the typed TSP, N-Queens, and VRP adapters. The legacy list-based TSP, N-Queens, and VRP problems remain available. Their stochastic variation trajectories are not claimed to equal the typed paths.

## Permutation values

`com.rafaelgpq.jsga.representation.Permutation` is an immutable sequence of distinct `int` identifiers.

- `Permutation.of(int...)` rejects duplicates and copies its input, so later changes to the array do not affect the value.
- `toArray()` returns a fresh copy; callers cannot mutate the stored order.
- Equality and `hashCode` are ordered: `[1, 0, 2]` and `[0, 1, 2]` are different values.
- `hasSameElementsAs(other)` compares the identifier universe while ignoring order. Operators require this precondition.

`Permutation` and the generic permutation operators accept arbitrary distinct `int` identifiers. Domain adapters impose their own canonical index universes: TSP city indices `0..n-1`, N-Queens positions `0..size-1`, and VRP customer IDs `0..n-1`.

## Crossover operators

Both operators implement `CrossoverOperator<Permutation>` and require parents that share one identifier universe. Cuts are zero-based and half-open: `[fromInclusive, toExclusive)`. Under both operators, an empty interval returns the second parent and the full interval returns the first parent, as the tests assert.

- **OX (`OrderedCrossover`)** copies the first parent's interval. The remaining identifiers come from the second parent in cyclic order, starting at `toExclusive`.
- **PMX (`PartiallyMappedCrossover`)** copies the first parent's interval. Outside positions take the second parent's identifier, then follow the interval mapping `first[i] -> second[i]` until they reach an unmapped identifier.

The randomized overload draws two bounded values for parents of size two or more, samples a nonempty interval, and never retries. Empty and singleton parents return without consuming randomness. The operators are stateless and never retain the supplied `Random`. The caller owns the RNG.

## Swap mutation

`SwapMutation` interprets the rate as the probability of one swap per call.

- A rate of zero, or a permutation of size below two, returns the input without drawing randomness.
- Otherwise it draws one `nextDouble()` gate. A gate at or above the rate returns the input.
- If the gate swaps, it draws two bounded positions and retries nothing; the positions are distinct.

## Typed TSP adapter

`PermutationTspProblem` takes `Permutation` tours over city indices `0..n-1`. Every tour must contain exactly those indices. Out-of-range or missing indices are rejected; the adapter does not silently remap identifiers.

Constructors:

| Constructor | Crossover | Mutation | Local search |
| --- | --- | --- | --- |
| `(cities)` | OX | swap | `NONE` |
| `(cities, policy)` | OX | swap | supplied policy |
| `(cities, policy, crossover, mutation)` | supplied | supplied | supplied policy |

The legacy `TspProblem(cities)` constructor defaults to `TWO_OPT`, and its list-based mutation semantics are unchanged. Use `TspProblem.LocalSearch` explicitly when choosing a policy for the typed adapter.

Local search runs after the adapter's variation callbacks (`crossover` and `mutate`). It never runs during initialization or scoring.

`GeneticAlgorithm.solve(problem, config)` uses the adapter's configured callbacks, so local search applies. The four-argument `solve(problem, config, crossover, mutation)` replaces those callbacks entirely; raw external operators bypass the adapter's local search. To keep the configured callbacks explicitly, pass method references:

```java
new GeneticAlgorithm().solve(problem, config, problem::crossover, problem::mutate);
```

## Typed N-Queens adapter

`PermutationNQueensProblem` represents a board as a permutation: position is the column and value is the row. The universe is exactly `0..size-1`, and the minimum size is four.

- `(size)` uses OX crossover and swap mutation.
- `(size, crossover, mutation)` accepts selected typed operators.

Fitness is the diagonal-conflict count, which is minimized. A board is solved exactly when `fitness == 0.0`.

## Typed VRP adapter

`PermutationVehicleRoutingProblem` takes locations and per-customer demands. Customer IDs `0..n-1` map to location indices `id+1`; location 0 is the depot. At least one customer is required.

A permutation is a customer order with no vehicle separators. The adapter copies its configuration and splits the order greedily: a customer starts a new route when adding its demand would exceed capacity. The comparison uses `(long) load + demand > capacity`, so large demands do not overflow. Each vehicle beyond `maxVehicles` adds a soft penalty, so fitness is the penalized objective value, not travel distance alone.

- `(locations, demands, capacity, maxVehicles)` uses OX crossover and swap mutation.
- The six-argument overload accepts selected typed operators.

The legacy `VehicleRoutingProblem` received the same overflow-safe comparison. This is an intentional boundary correction, so historical scores for overflowing demands are not expected to be unchanged.

## Objective and stopping semantics

| Domain | Fitness minimized | Solved predicate | Important consequence |
| --- | --- | --- | --- |
| TSP | Closed-tour distance | No solved shortcut | Runs configured generation budget unless an optional direct-evaluation budget stops it earlier |
| N-Queens | Diagonal-conflict count | Exactly fitness == 0.0 | Can stop immediately after initialization or at a generation boundary |
| VRP | Greedy split distance plus excess-vehicle penalties | No solved shortcut, including at 0.0 | A zero-score singleton has no solved shortcut; optional direct-evaluation limits still apply |

The generic runner (`GeneticAlgorithm`) defaults to tournament selection and keeps one elite. It stops after `maxGenerations`, when the domain reports the best solution as solved at a completed-population boundary, or when an optional direct-evaluation budget cannot admit another complete generation. For the default solve entry points, its evaluation count is `evaluations = N + generations * (N - 1)`: N initial objective calls, then one elite preserved and N-1 children evaluated per completed generation. Use the actual executed generation count. Internal local-search distance calculations are not extra runner objective callbacks.

The six-argument OptimizationConfig constructor keeps evaluation budgets disabled. The seven-argument constructor appends `long maxEvaluations` after `seed`: zero disables the cap; a positive value must be at least N. Default one-elite generations require N-1 remaining evaluations. Explicit replacement requires its planned positive M instead, so the runner never exceeds the direct-call cap and may leave a remainder unused. `OptimizationResult.getTerminationReason()` reports SOLVED, GENERATION_LIMIT, or EVALUATION_BUDGET. Solved is checked after full initialization and each completed generation, after any observation. For an unsolved run at its generation limit, GENERATION_LIMIT wins an exact-budget tie. See [EVALUATION_ACCOUNTING.md](EVALUATION_ACCOUNTING.md) for precedence, failure and callback-metering boundaries.

The two-argument `solve(problem, config)` uses the problem's configured callbacks. The four-argument `solve(problem, config, crossover, mutation)` replaces them. For TSP, raw operators bypass adapter local search, as described above.

Existing solve overloads retain one elite. Named solveWithReplacement entry points accept a ReplacementPolicy, such as new GenerationalReplacement<>(E) or new SteadyStateReplacement<>(), and optionally an observer. Fixed generational E gives N+G*(N-E) direct evaluations; steady-state uses N+G even for rejected children. A general policy gives N+sum(Mg) for its admitted plans. SteadyStateReplacement keeps parent order and replaces the first worst slot only for a strictly better child; ties are rejected. It adds no replacement RNG draw and leaves existing solve defaults unchanged. See [EVOLUTION_POLICIES.md](EVOLUTION_POLICIES.md) for the exact API, planning, survivor identity and best-ever versus population-statistics rules. Fitness scaling and generic checkpoints remain unavailable; binary checkpoint support does not extend to this runner. Prepared selection is selectable through the five-argument solve overload; the six-argument solve overload adds opt-in observations. All existing example Java/output blocks retain their original defaults and outputs.

## Run RNG and operator contracts

Each run uses the `Random` it owns for initialization and for both operators. Calling `solve` again with the same seed creates fresh RNG state and reproduces the same result. Solutions are immutable. The built-in permutation operators are stateless. A custom operator must document and satisfy its own state and thread-safety obligations.

## Configuration order

`OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L)` takes these parameters in order:

| Position | Constructor parameter | Getter | Value in the example |
| --- | --- | --- | --- |
| 1 | `populationSize` | `getPopulationSize()` | 8 |
| 2 | `maxGenerations` | `getMaxGenerations()` | 5 |
| 3 | `tournamentSize` | `getTournamentSize()` | 3 |
| 4 | `crossoverRate` | `getCrossoverRate()` | 1.0 |
| 5 | `mutationRate` | `getMutationRate()` | 0.25 |
| 6 | `seed` | `getSeed()` | 73 |

An optional seventh constructor parameter is `long maxEvaluations`, exposed by `getMaxEvaluations()`. For example, `new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L, 22L)` admits at most two complete reproduction generations after initialization. The six-argument example above has `getMaxEvaluations() == 0`, so its evaluation budget is unlimited.

## Complete example: TSP

The block below is compiled and run as-is. It is not a tracked source file in this repository.

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.PartiallyMappedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.List;
import java.util.Locale;

public final class PermutationTspExample {
    public static void main(String[] args) {
        var cities = List.of(new TspProblem.City(0, 0), new TspProblem.City(4, 0),
                new TspProblem.City(4, 3), new TspProblem.City(0, 3));
        var config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);
        for (var policy : TspProblem.LocalSearch.values()) {
            run("OX", new OrderedCrossover(), cities, config, policy);
            run("PMX", new PartiallyMappedCrossover(), cities, config, policy);
        }
    }

    private static void run(String label, CrossoverOperator<Permutation> crossover,
                            List<TspProblem.City> cities, OptimizationConfig config,
                            TspProblem.LocalSearch policy) {
        var problem = new PermutationTspProblem(cities, policy, crossover, new SwapMutation());
        var result = new GeneticAlgorithm().solve(problem, config);
        System.out.printf(Locale.US,
                "%s/%s tour=%s distance=%.6f generations=%d evaluations=%d%n",
                label, policy, result.getBestSolution(), result.getBestFitness(),
                result.getGenerations(), result.getEvaluations());
    }
}
```

Expected output for this small fixture and seed:

```text
OX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
OX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
```

Matching outcomes on this easy rectangle do not establish equivalent operators or comparative performance. The evaluation count is 8 initial evaluations plus 5 generations of 7 nonelite evaluations, which is 43. This formula describes this runner and configuration without early termination. Local-search distance calculations are not additional runner objective callbacks.

## Complete example: reuse across domains

This second example runs typed N-Queens and VRP problems through the same runner, with OX and PMX, plus two stopping cases. It is compiled and run as-is. It is not a tracked source file in this repository.

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.PartiallyMappedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.optimization.problems.PermutationNQueensProblem;
import com.rafaelgpq.jsga.optimization.problems.PermutationVehicleRoutingProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.List;
import java.util.Locale;

public final class PermutationReuseExample {
    public static void main(String[] args) {
        var config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);
        var locations = List.of(new TspProblem.City(0, 0), new TspProblem.City(1, 0),
                new TspProblem.City(2, 0), new TspProblem.City(3, 0), new TspProblem.City(4, 0));
        for (boolean pmx : new boolean[]{false, true}) {
            CrossoverOperator<Permutation> crossover = pmx
                    ? new PartiallyMappedCrossover() : new OrderedCrossover();
            String label = pmx ? "PMX" : "OX";
            run("NQUEENS/" + label,
                    new PermutationNQueensProblem(8, crossover, new SwapMutation()), config);
            run("VRP/" + label, new PermutationVehicleRoutingProblem(
                    locations, new int[]{2, 1, 2, 1}, 3, 2, crossover, new SwapMutation()), config);
        }
        run("NQUEENS/INITIAL", new PermutationNQueensProblem(4),
                new OptimizationConfig(8, 5, 3, 1.0, 0.25, 8L));
        run("VRP/ZERO_SINGLETON", new PermutationVehicleRoutingProblem(List.of(
                new TspProblem.City(0, 0), new TspProblem.City(0, 0)), new int[]{1}, 1, 1), config);
    }

    private static void run(String label, OptimizationProblem<Permutation> problem,
                            OptimizationConfig config) {
        var result = new GeneticAlgorithm().solve(problem, config);
        System.out.printf(Locale.US,
                "%s solution=%s fitness=%.6f generations=%d evaluations=%d%n",
                label, result.getBestSolution(), result.getBestFitness(),
                result.getGenerations(), result.getEvaluations());
    }
}
```

Expected output for these exact fixtures and seeds:

```text
NQUEENS/OX solution=[1, 4, 6, 0, 3, 5, 7, 2] fitness=1.000000 generations=5 evaluations=43
VRP/OX solution=[2, 3, 1, 0] fitness=12.000000 generations=5 evaluations=43
NQUEENS/PMX solution=[2, 7, 6, 1, 3, 5, 0, 4] fitness=1.000000 generations=5 evaluations=43
VRP/PMX solution=[2, 3, 1, 0] fitness=12.000000 generations=5 evaluations=43
NQUEENS/INITIAL solution=[1, 3, 0, 2] fitness=0.000000 generations=0 evaluations=8
VRP/ZERO_SINGLETON solution=[0] fitness=0.000000 generations=5 evaluations=43
```

The two size-8 N-Queens runs finish with one diagonal conflict rather than a solved board. No universal convergence guarantee is claimed. The size-4 initialization example demonstrates immediate solved stopping. The zero-score VRP singleton deliberately demonstrates the different stopping semantics: with the examples' default unlimited evaluation budget, it still runs the full generation budget. Matching outputs on this easy routing fixture do not prove equivalent operators, optimality in general, or comparative performance.

## Compile and run

The commands below assume the repository root and a local build (`bash ./mvnw clean verify`), which produces `target/jsga-1.0-SNAPSHOT.jar`. Save each example as its own `.java` file (`PermutationTspExample.java` and `PermutationReuseExample.java`) in a folder outside the repository, then set `EXAMPLE_DIR` to that folder.

```bash
JSGA_JAR="$(pwd)/target/jsga-1.0-SNAPSHOT.jar"
mkdir -p "$EXAMPLE_DIR/classes"
javac --release 17 -cp "$JSGA_JAR" -d "$EXAMPLE_DIR/classes" "$EXAMPLE_DIR/PermutationTspExample.java" "$EXAMPLE_DIR/PermutationReuseExample.java"
java -Duser.language=en -Duser.country=US -cp "$EXAMPLE_DIR/classes:$JSGA_JAR" PermutationTspExample
java -Duser.language=en -Duser.country=US -cp "$EXAMPLE_DIR/classes:$JSGA_JAR" PermutationReuseExample
```

The classpath separator is `:` on macOS and Linux. On Windows, use `;`.

Both examples use `Locale.US` explicitly in `printf`. A German host locale must not change their output; the `de`/`DE` run below is a regression environment only. The library does not set the JVM default locale, and callers should not either.

Compiling with `--release 17` verifies source and API compatibility with Java 17, but it does not certify runtime behavior on a Java 17 JVM.
